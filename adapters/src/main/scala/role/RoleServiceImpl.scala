package org.aulune.rajtigo
package adapters
package role


import application.role.CreateRoleRequest
import application.role.RoleResource
import application.role.RoleService
import domain.permission.PermissionId
import domain.permission.PermissionRepository
import domain.resource.ResourceTypeId
import domain.role.Role
import domain.role.RoleConstraint
import domain.role.RoleName
import domain.role.RoleRepository
import domain.Namespace
import domain.Description

import cats.MonadThrow
import cats.data.EitherT
import cats.syntax.all.given
import org.aulune.commons.errors.ErrorResponse
import org.typelevel.log4cats.Logger.eitherTLogger
import org.typelevel.log4cats.Logger
import org.typelevel.log4cats.LoggerFactory


/** [[RoleService]] implementation. */
object RoleServiceImpl:
  /** Builds an instance.
   *  @param ownership reserved namespace-ownership identities.
   *  @param roleRepo [[RoleRepository]] implementation.
   *  @param permissionRepo [[PermissionRepository]] implementation, used to
   *    check the caller's namespace-management rights.
   *  @param tokenVerifier verifies callers' access tokens.
   *  @tparam F effect type.
   */
  def build[F[_]: MonadThrow: LoggerFactory](
      ownership: NamespaceOwnership,
      roleRepo: RoleRepository[F],
      permissionRepo: PermissionRepository[F],
      tokenVerifier: AccessTokenVerifier[F],
  ): F[RoleService[F]] =
    new RoleServiceImpl(ownership, roleRepo, permissionRepo, tokenVerifier)
      .pure[F]


private final class RoleServiceImpl[F[_]: MonadThrow: LoggerFactory](
    ownership: NamespaceOwnership,
    roleRepo: RoleRepository[F],
    protected val repo: PermissionRepository[F],
    protected val tokenVerifier: AccessTokenVerifier[F],
) extends RoleService[F]
    with PermissionAuthorization[F]:

  private given Logger[F] = LoggerFactory[F].getLogger

  protected val manageNamespaceIdentity: PermissionId =
    ownership.managePermission.id
  protected val namespaceResourceType: ResourceTypeId =
    ownership.namespaceResourceType.id

  protected val managementDeniedError: ErrorResponse =
    RoleServiceErrorResponses.PermissionManagementDenied

  override def create(
      request: CreateRoleRequest,
      accessToken: String,
  ): F[Either[ErrorResponse, RoleResource]] = (for
    _ <- eitherTLogger.info(s"Role create request: $request")
    caller <- authenticate(accessToken)
    namespace <- EitherT.fromOption(
      Namespace(request.namespace),
      RoleServiceErrorResponses.InvalidRole,
    )
    _ <- requireNamespaceManageRights(caller, namespace)
    role <- EitherT.fromOption(
      makeRole(request, namespace),
      RoleServiceErrorResponses.InvalidRole,
    )
    result <- EitherT(roleRepo.persist(role).map {
      case Right(r)                            => r.asRight[ErrorResponse]
      case Left(RoleConstraint.UniqueIdentity) =>
        RoleServiceErrorResponses.RoleAlreadyExists.asLeft
    })
  yield toResource(result)).value.handleErrorWith(handleInternal)

  /** Parses a role out of a request, given its already-parsed namespace. */
  private def makeRole(
      request: CreateRoleRequest,
      namespace: Namespace,
  ): Option[Role] =
    for
      nm <- RoleName(request.name)
      desc <- Description(request.description)
      permissions <- request.permissions.toList.traverse(PermissionId.decode)
      resourceTypes <- request.resourceTypes.toList
        .traverse(ResourceTypeId.decode)
      role <- Role(
        namespace = namespace,
        name = nm,
        description = desc,
        permissions = permissions.toSet,
        resourceTypes = resourceTypes.toSet,
      )
    yield role

  /** Makes a [[RoleResource]] out of a domain [[Role]]. */
  private def toResource(r: Role): RoleResource = RoleResource(
    namespace = r.namespace,
    name = r.name,
    description = r.description,
    permissions = r.permissions.toSeq.map(_.encoded),
    resourceTypes = r.resourceTypes.toSeq.map(_.encoded),
  )

  /** Logs any error and returns internal error response. */
  private def handleInternal[A](e: Throwable) =
    for _ <- Logger[F].error(e)("Uncaught exception.")
    yield Internal.asLeft[A]
