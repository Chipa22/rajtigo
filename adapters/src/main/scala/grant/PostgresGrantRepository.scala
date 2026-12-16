package org.aulune.rajtigo
package adapters
package grant


import permission.PermissionMetas.given
import resource.ResourceMetas.given
import role.RoleMetas.given
import domain.grant.Grant
import domain.grant.GrantConstraint
import domain.grant.GrantId
import domain.grant.GrantRepository
import domain.resource.Resource
import domain.resource.ResourceTypeId
import domain.role.RoleId
import domain.role.RoleRepository
import domain.Namespace
import domain.UserId

import cats.effect.MonadCancelThrow
import cats.syntax.all.given
import doobie.Meta
import doobie.implicits.toSqlInterpolator
import doobie.postgres.implicits.given
import doobie.syntax.all.given
import doobie.ConnectionIO
import doobie.Transactor

import java.time.Instant


/** [[GrantRepository]] implementation via PostgreSQL. */
object PostgresGrantRepository:
  /** Builds an instance.
   *  @param transactor [[Transactor]] instance.
   *  @param roleRepository used to reconstruct a fetched grant's role.
   *  @tparam F effect type.
   */
  def build[F[_]: MonadCancelThrow](
      transactor: Transactor[F],
      roleRepository: RoleRepository[F],
  ): F[GrantRepository[F]] =
    new PostgresGrantRepository[F](transactor, roleRepository).pure[F]


private final class PostgresGrantRepository[F[_]: MonadCancelThrow](
    transactor: Transactor[F],
    roleRepository: RoleRepository[F],
) extends GrantRepository[F]:

  private given Meta[UserId] = Meta[String].imap(UserId.apply)(identity)

  /** A resource key that can never match a real row, used when a grant's
   *  resource type isn't registered.
   */
  private val UnmatchableResourceKey = " "

  override def get(id: GrantId): F[Option[Grant]] =
    val program =
      for
        referenceIdO <- lookupRoleId(id.role)
        grantedAtO <- referenceIdO.flatTraverse { referenceId =>
          resourceKeyOf(id.resource).flatMap { key =>
            sql"""
            |SELECT granted_at FROM rajtigo.role_grants
            |WHERE role = $referenceId
            |AND user_id = ${id.user}
            |AND resource_key = $key""".stripMargin.query[Instant].option
          }
        }
      yield grantedAtO
    program.transact(transactor).flatMap {
      case None            => Option.empty[Grant].pure[F]
      case Some(grantedAt) => roleRepository
          .get(id.role)
          .map(
            _.map(Grant.unsafe(id.user, _, id.resource, grantedAt)),
          )
    }
  end get

  override def persist(elem: Grant): F[Either[GrantConstraint, Grant]] =
    val program: ConnectionIO[Either[GrantConstraint, Unit]] =
      for
        referenceIdO <- lookupRoleId(elem.role)
        result <- referenceIdO match
          case None =>
            GrantConstraint.RoleExists.asLeft[Unit].pure[ConnectionIO]
          case Some(referenceId) => elem.resource match
              case None => sql"""
                |INSERT INTO rajtigo.role_grants (user_id, role, granted_at)
                |VALUES (${elem.user}, $referenceId, ${elem.grantedAt})
                |ON CONFLICT (role, user_id, resource_key) DO NOTHING
                |""".stripMargin.update.run.as(().asRight[GrantConstraint])
              case Some(ref) => lookupResourceTypeId(ref.resourceType).flatMap {
                  case None => GrantConstraint.ResourceTypeExists
                      .asLeft[Unit]
                      .pure[ConnectionIO]
                  case Some(resourceTypeId) => sql"""
                    |INSERT INTO rajtigo.role_grants
                    |  (user_id, role, resource_type, resource_id, granted_at)
                    |VALUES (
                    |  ${elem.user}, $referenceId, $resourceTypeId,
                    |  ${ref.resourceId}, ${elem.grantedAt}
                    |)
                    |ON CONFLICT (role, user_id, resource_key)
                    |DO NOTHING""".stripMargin.update.run
                      .as(().asRight[GrantConstraint])
                }
      yield result
    program.transact(transactor).map(_.as(elem))
  end persist

  override def revoke(id: GrantId): F[Boolean] =
    val program =
      for
        referenceIdO <- lookupRoleId(id.role)
        result <- referenceIdO match
          case None              => false.pure[ConnectionIO]
          case Some(referenceId) => resourceKeyOf(id.resource).flatMap { key =>
              sql"""
              |DELETE FROM rajtigo.role_grants
              |WHERE role = $referenceId
              |AND user_id = ${id.user}
              |AND resource_key = $key""".stripMargin.update.run.as(true)
            }
      yield result
    program.transact(transactor)
  end revoke

  /** Looks up a role's reference ID, if it's registered. */
  private def lookupRoleId(role: RoleId): ConnectionIO[Option[Int]] = sql"""
      |SELECT reference_id FROM rajtigo.roles
      |WHERE namespace = ${role.namespace}
      |AND name = ${role.name}""".stripMargin.query[Int].option

  /** Looks up a resource type's reference ID, if it's registered. */
  private def lookupResourceTypeId(
      resourceType: ResourceTypeId,
  ): ConnectionIO[Option[Int]] = sql"""
    |SELECT reference_id FROM rajtigo.resource_types
    |WHERE namespace = ${resourceType.namespace}
    |AND name = ${resourceType.name}""".stripMargin.query[Int].option

  /** Computes the `resource_key` value matching the given resource reference,
   *  as produced by the `role_grants.resource_key` generated column. Returns a
   *  key that can't match any row if the resource's type isn't registered.
   */
  private def resourceKeyOf(
      resource: Option[Resource],
  ): ConnectionIO[String] = resource match
    case None      => ":".pure[ConnectionIO]
    case Some(ref) => lookupResourceTypeId(ref.resourceType).map {
        case Some(resourceTypeId) => s"$resourceTypeId:${ref.resourceId}"
        case None => s"$UnmatchableResourceKey:${ref.resourceId}"
      }
