package org.aulune.rajtigo


import adapters.permission.PostgresPermissionRepository
import adapters.resource.PostgresResourceTypeRepository
import adapters.role.PostgresRoleRepository
import adapters.grant.PostgresGrantRepository
import adapters.NamespaceOwnership
import domain.Namespace
import domain.resource.ResourceId
import domain.resource.Resource
import domain.grant.Grant

import cats.effect.ExitCode
import cats.effect.IO
import cats.effect.IOApp
import cats.effect.kernel.Clock
import cats.syntax.all.given
import doobie.Transactor
import org.aulune.rajtigo.domain.UserId
import org.typelevel.log4cats.LoggerFactory
import org.typelevel.log4cats.slf4j.Slf4jFactory
import pureconfig.ConfigSource


/** Bootstrap tool that grants a user rights to manage a namespace, writing
 *  directly to the database. Used once per namespace, to claim it for whichever
 *  user/service owns it, since no HTTP endpoint exposes claiming a namespace no
 *  one owns yet.
 *
 *  Usage: `runMain org.aulune.rajtigo.Cli <user-id> <namespace>`
 */
object Cli extends IOApp:
  private given LoggerFactory[IO] = Slf4jFactory.create[IO]

  private val config = ConfigSource.defaultReference.loadOrThrow[Config]
  private val transactor = Transactor.fromDriverManager[IO](
    driver = classOf[org.postgresql.Driver].getName,
    url = config.postgres.uri,
    user = config.postgres.user,
    password = config.postgres.password,
    logHandler = None,
  )

  override def run(args: List[String]): IO[ExitCode] = args match
    case userIdArg :: namespaceArg :: Nil =>
      claimNamespace(userIdArg, namespaceArg).as(ExitCode.Success)
    case _ => IO.println("Usage: Cli <user-id> <namespace>").as(ExitCode.Error)

  private def claimNamespace(
      userIdArg: String,
      namespaceArg: String,
  ): IO[Unit] =
    val userId = UserId(userIdArg)
    for
      resourceId <- fromOption(
        Namespace(namespaceArg).flatMap(ns => ResourceId(ns)),
        "Namespace must contain only lowercase letters a-z and underscores.",
      )
      permissionRepo <- PostgresPermissionRepository.build[IO](transactor)
      resourceTypeRepo <- PostgresResourceTypeRepository.build[IO](transactor)
      roleRepo <- PostgresRoleRepository.build[IO](transactor)
      grantRepo <- PostgresGrantRepository.build[IO](transactor, roleRepo)
      ownership <- NamespaceOwnership.build[IO](
        namespace = config.services.namespaceOwnership.namespace,
        permissionName = config.services.namespaceOwnership.permissionName,
        permissionDescription =
          config.services.namespaceOwnership.permissionDescription,
        roleName = config.services.namespaceOwnership.roleName,
        roleDescription = config.services.namespaceOwnership.roleDescription,
        permissionRepo = permissionRepo,
        resourceTypeRepo = resourceTypeRepo,
        roleRepo = roleRepo,
      )
      resource = Resource(
        ownership.namespaceResourceType.id,
        resourceId,
      )
      now <- Clock[IO].realTimeInstant
      grant <- fromOption(
        Grant(userId, ownership.ownerRole, Some(resource), now),
        s"Invalid namespace: $namespaceArg",
      )
      persisted <- grantRepo.persist(grant)
      _ <- persisted match
        case Right(_) => IO.println(s"Granted $userId rights to manage $namespaceArg.")
        case Left(reason) => IO.raiseError[Unit](new IllegalStateException(s"Grant failed: $reason"))
    yield ()

  private def fromOption[A](o: Option[A], message: String): IO[A] =
    IO.fromOption(o)(new IllegalArgumentException(message))
