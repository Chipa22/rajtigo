package org.aulune.rajtigo
package adapters
package resource


import ResourceMetas.given
import permission.PermissionMetas.given
import domain.resource.ResourceType
import domain.resource.ResourceTypeConstraint
import domain.resource.ResourceTypeName
import domain.resource.ResourceTypeRepository

import cats.effect.MonadCancelThrow
import cats.syntax.all.given
import doobie.implicits.toSqlInterpolator
import doobie.syntax.all.given
import doobie.Transactor
import org.aulune.rajtigo.domain.Namespace
import org.aulune.rajtigo.domain.Description
import org.postgresql.util.PSQLException


/** [[ResourceTypeRepository]] implementation via PostgreSQL. */
object PostgresResourceTypeRepository:
  /** Builds an instance.
   *  @param transactor [[Transactor]] instance.
   *  @tparam F effect type.
   */
  def build[F[_]: MonadCancelThrow](
      transactor: Transactor[F],
  ): F[ResourceTypeRepository[F]] =
    new PostgresResourceTypeRepository[F](transactor).pure[F]

  private val constraintMap = Map(
    "resource_types_pkey" -> ResourceTypeConstraint.UniqueIdentity,
  )

  /** If `e` is a unique-violation error for one of `constraintMap`'s
   *  constraints, returns the violated [[ResourceTypeConstraint]].
   *  @param e error to inspect.
   */
  private def violatedConstraint(
      e: Throwable,
  ): Option[ResourceTypeConstraint] = e match
    case e: PSQLException => Option(e.getServerErrorMessage)
        .flatMap(m => Option(m.getConstraint))
        .flatMap(constraintMap.get)
    case _ => None

end PostgresResourceTypeRepository


private final class PostgresResourceTypeRepository[F[_]: MonadCancelThrow](
    transactor: Transactor[F],
) extends ResourceTypeRepository[F]:

  override def persist(
      elem: ResourceType,
  ): F[Either[ResourceTypeConstraint, ResourceType]] = sql"""
    |INSERT INTO rajtigo.resource_types (namespace, name, description)
    |VALUES (
    |  ${elem.namespace},
    |  ${elem.name},
    |  ${elem.description}
    |)""".stripMargin.update.run
    .as(elem)
    .transact(transactor)
    .attempt
    .flatMap {
      case Right(rt) => rt.asRight[ResourceTypeConstraint].pure[F]
      case Left(e) => PostgresResourceTypeRepository.violatedConstraint(e) match
          case Some(c) => c.asLeft[ResourceType].pure[F]
          case None    => e.raiseError
    }

  override def get(
      namespace: Namespace,
      name: ResourceTypeName,
  ): F[Option[ResourceType]] = sql"""
    |SELECT namespace, name, description FROM rajtigo.resource_types
    |WHERE namespace = $namespace
    |AND name = $name""".stripMargin
    .query[(Namespace, ResourceTypeName, Description)]
    .option
    .map(_.map { case (ns, nm, desc) => ResourceType.unsafe(ns, nm, desc) })
    .transact(transactor)
