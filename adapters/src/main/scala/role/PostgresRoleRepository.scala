package org.aulune.rajtigo
package adapters
package role


import RoleMetas.given
import permission.PermissionMetas.given
import resource.ResourceMetas.given
import domain.permission.PermissionId
import domain.permission.PermissionName
import domain.resource.ResourceTypeId
import domain.resource.ResourceTypeName
import domain.role.Role
import domain.role.RoleConstraint
import domain.role.RoleId
import domain.role.RoleRepository
import domain.Namespace
import domain.Description

import cats.effect.MonadCancelThrow
import cats.syntax.all.given
import doobie.implicits.toSqlInterpolator
import doobie.syntax.all.given
import doobie.ConnectionIO
import doobie.Transactor
import org.postgresql.util.PSQLException


/** [[RoleRepository]] implementation via PostgreSQL. */
object PostgresRoleRepository:
  /** Builds an instance.
   *  @param transactor [[Transactor]] instance.
   *  @tparam F effect type.
   */
  def build[F[_]: MonadCancelThrow](
      transactor: Transactor[F],
  ): F[RoleRepository[F]] = new PostgresRoleRepository[F](transactor).pure[F]

  private val constraintMap = Map(
    "roles_pkey" -> RoleConstraint.UniqueIdentity,
  )

  /** If `e` is a unique-violation error for one of `constraintMap`'s
   *  constraints, returns the violated [[RoleConstraint]].
   *  @param e error to inspect.
   */
  private def violatedConstraint(e: Throwable): Option[RoleConstraint] = e match
    case e: PSQLException => Option(e.getServerErrorMessage)
        .flatMap(m => Option(m.getConstraint))
        .flatMap(constraintMap.get)
    case _ => None

end PostgresRoleRepository


private final class PostgresRoleRepository[F[_]: MonadCancelThrow](
    transactor: Transactor[F],
) extends RoleRepository[F]:

  override def persist(elem: Role): F[Either[RoleConstraint, Role]] =
    val program: ConnectionIO[Role] =
      for
        referenceId <- sql"""
        |INSERT INTO rajtigo.roles (namespace, name, description)
        |VALUES (${elem.namespace}, ${elem.name}, ${elem.description})
        |RETURNING reference_id""".stripMargin.query[Int].unique
        _ <- elem.permissions.toList.traverse { permission =>
          sql"""
          |INSERT INTO rajtigo.role_permissions (role, permission)
          |SELECT $referenceId, reference_id FROM rajtigo.permissions
          |WHERE namespace = ${permission.namespace}
          |AND name = ${permission.name}""".stripMargin.update.run
        }
        _ <- elem.resourceTypes.toList.traverse { resourceType =>
          sql"""
          |INSERT INTO rajtigo.role_resource_types (role, resource_type)
          |SELECT $referenceId, reference_id FROM rajtigo.resource_types
          |WHERE namespace = ${resourceType.namespace}
          |AND name = ${resourceType.name}""".stripMargin.update.run
        }
      yield elem
    program.transact(transactor).attempt.flatMap {
      case Right(r) => r.asRight[RoleConstraint].pure[F]
      case Left(e)  => PostgresRoleRepository.violatedConstraint(e) match
          case Some(c) => c.asLeft[Role].pure[F]
          case None    => e.raiseError
    }
  end persist

  override def get(role: RoleId): F[Option[Role]] =
    val program =
      for
        referenceIdO <- lookupRoleId(role)
        result <- referenceIdO.traverse { referenceId =>
          for
            description <- sql"""
            |SELECT description FROM rajtigo.roles
            |WHERE reference_id = $referenceId""".stripMargin
              .query[Description]
              .unique
            permissionRows <- sql"""
            |SELECT p.namespace, p.name
            |FROM rajtigo.role_permissions rp
            |JOIN rajtigo.permissions p ON p.reference_id = rp.permission
            |WHERE rp.role = $referenceId""".stripMargin
              .query[(Namespace, PermissionName)]
              .to[Set]
            resourceTypeRows <- sql"""
            |SELECT rt.namespace, rt.name
            |FROM rajtigo.role_resource_types rrt
            |JOIN rajtigo.resource_types rt
            |  ON rt.reference_id = rrt.resource_type
            |WHERE rrt.role = $referenceId""".stripMargin
              .query[(Namespace, ResourceTypeName)]
              .to[Set]
          yield Role.unsafe(
            namespace = role.namespace,
            name = role.name,
            description = description,
            permissions =
              permissionRows.map { case (ns, nm) => PermissionId(ns, nm) },
            resourceTypes = resourceTypeRows.map { case (ns, nm) =>
              ResourceTypeId(ns, nm)
            },
          )
        }
      yield result
    program.transact(transactor)
  end get

  /** Looks up a role's reference ID, if it's registered. */
  private def lookupRoleId(role: RoleId): ConnectionIO[Option[Int]] = sql"""
      |SELECT reference_id FROM rajtigo.roles
      |WHERE namespace = ${role.namespace}
      |AND name = ${role.name}""".stripMargin.query[Int].option
