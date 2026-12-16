package org.aulune.rajtigo


import adapters.permission.PermissionServiceImpl
import adapters.permission.PostgresPermissionRepository
import adapters.resource.PostgresResourceTypeRepository
import adapters.resource.ResourceTypeServiceImpl
import adapters.role.PostgresRoleRepository
import adapters.role.RoleServiceImpl
import adapters.grant.GrantServiceImpl
import adapters.grant.PostgresGrantRepository
import adapters.JwtAccessTokenVerifier
import adapters.NamespaceOwnership
import api.permission.PermissionController
import api.resource.ResourceTypeController
import api.role.RoleController
import api.OpenApiDocumentation
import api.grant.GrantController
import migrations.Migrations

import cats.effect.kernel.Resource
import cats.effect.Async
import cats.effect.IO
import cats.effect.IOApp
import cats.syntax.all.given
import doobie.Transactor
import fs2.io.net.Network
import org.http4s.ember.server.EmberServerBuilder
import org.http4s.server.Router
import org.http4s.HttpRoutes
import org.http4s.server
import org.typelevel.log4cats.LoggerFactory
import org.typelevel.log4cats.slf4j.Slf4jFactory
import pureconfig.ConfigSource
import sttp.apispec.openapi.Server
import sttp.apispec.openapi.circe.yaml.RichOpenAPI
import sttp.tapir.server.ServerEndpoint
import sttp.tapir.server.http4s.Http4sServerInterpreter
import sttp.tapir.swagger.SwaggerUI


/** Main class. */
object App extends IOApp.Simple:
  private given loggerFactory: LoggerFactory[IO] = Slf4jFactory.create[IO]

  private val config = ConfigSource.defaultReference.loadOrThrow[Config]
  private val transactor = Transactor.fromDriverManager[IO](
    driver = classOf[org.postgresql.Driver].getName,
    url = config.postgres.uri,
    user = config.postgres.user,
    password = config.postgres.password,
    logHandler = None,
  )

  override def run: IO[Unit] =
    for
      _ <- Migrations.run[IO](
        config.postgres.uri,
        config.postgres.user,
        config.postgres.password,
        "db/changelog/db.changelog-master.xml",
      )
      permissionRepo <- PostgresPermissionRepository.build[IO](transactor)
      resourceTypeRepo <- PostgresResourceTypeRepository.build[IO](transactor)
      roleRepo <- PostgresRoleRepository.build[IO](transactor)
      grantRepo <- PostgresGrantRepository.build[IO](transactor, roleRepo)
      tokenVerifier <- JwtAccessTokenVerifier.build[IO](
        audience = config.services.jwt.audience,
        issuer = config.services.jwt.issuer,
        publicKeyPem = config.services.jwt.publicKeyPem,
      )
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
      permissionService <- PermissionServiceImpl.build[IO](
        ownership = ownership,
        repo = permissionRepo,
        tokenVerifier = tokenVerifier,
      )
      resourceTypeService <- ResourceTypeServiceImpl.build[IO](
        ownership = ownership,
        resourceTypeRepo = resourceTypeRepo,
        permissionRepo = permissionRepo,
        tokenVerifier = tokenVerifier,
      )
      roleService <- RoleServiceImpl.build[IO](
        ownership = ownership,
        roleRepo = roleRepo,
        permissionRepo = permissionRepo,
        tokenVerifier = tokenVerifier,
      )
      grantService <- GrantServiceImpl.build[IO](
        ownership = ownership,
        roleRepo = roleRepo,
        grantRepo = grantRepo,
        permissionRepo = permissionRepo,
        tokenVerifier = tokenVerifier,
      )
      permissions = new PermissionController[IO](permissionService)
      resourceTypes = new ResourceTypeController[IO](resourceTypeService)
      roles = new RoleController[IO](roleService)
      grants = new GrantController[IO](grantService)
      endpoints = permissions.endpoints ++ resourceTypes.endpoints ++
        roles.endpoints ++ grants.endpoints
      _ <- makeServer[IO](endpoints).use(_ => IO.never)
    yield ()

  private def makeServer[F[_]: Async: Network](
      endpoints: List[ServerEndpoint[Any, F]],
  ): Resource[F, server.Server] = EmberServerBuilder
    .default[F]
    .withHost(config.app.host)
    .withPort(config.app.port)
    .withHttpApp(makeRoutes(List("v1"), endpoints, config).orNotFound)
    .build

  private def makeRoutes[F[_]: Async](
      mountPoint: List[String],
      endpoints: List[ServerEndpoint[Any, F]],
      config: Config,
  ) =
    val appRoutes = Http4sServerInterpreter[F]().toRoutes(endpoints)
    val docsRoutes = makeSwaggerRoutes(mountPoint, endpoints, config)
    Router("/" + mountPoint.mkString("/") -> (appRoutes <+> docsRoutes))

  private def makeSwaggerRoutes[F[_]: Async](
      mountPoint: List[String],
      endpoints: List[ServerEndpoint[Any, F]],
      config: Config,
  ) = Http4sServerInterpreter[F]().toRoutes {
    val openApi = OpenApiDocumentation
      .generate(endpoints.map(_.endpoint), config.app.name, config.app.version)
      .addServer(
        Server(
          s"http://localhost:${config.app.port}/${mountPoint.mkString("/")}",
        )
          .description("Local development server"),
      )
    SwaggerUI[F](openApi.toYaml)
  }
