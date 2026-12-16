package org.aulune.rajtigo
package adapters
package grant


import application.grant.CheckPermissionRequest
import application.grant.CheckPermissionResponse
import application.grant.CreateGrantRequest
import application.grant.GrantResource
import application.grant.ResourceReference as ResourceReferenceDto
import application.grant.GrantService
import domain.permission.PermissionId
import domain.permission.PermissionRepository
import domain.resource.ResourceId
import domain.resource.Resource
import domain.resource.ResourceTypeId
import domain.grant.Grant
import domain.grant.GrantConstraint
import domain.grant.GrantId
import domain.grant.GrantRepository
import domain.role.RoleId
import domain.role.RoleRepository
import domain.Namespace
import domain.UserId

import cats.MonadThrow
import cats.data.EitherT
import cats.effect.kernel.Clock
import cats.syntax.all.given
import org.aulune.commons.errors.ErrorResponse
import org.typelevel.log4cats.Logger.eitherTLogger
import org.typelevel.log4cats.Logger
import org.typelevel.log4cats.LoggerFactory

import GrantServiceErrorResponses as Errors


/** [[GrantService]] implementation. */
object GrantServiceImpl:
  /** Builds an instance.
   *  @param ownership reserved namespace-ownership identities.
   *  @param roleRepo [[RoleRepository]] implementation, used to look up role
   *    definitions.
   *  @param grantRepo [[GrantRepository]] implementation.
   *  @param permissionRepo [[PermissionRepository]] implementation, used to
   *    check the caller's namespace-management rights and to check permissions.
   *  @param tokenVerifier verifies callers' access tokens.
   *  @tparam F effect type.
   */
  def build[F[_]: MonadThrow: Clock: LoggerFactory](
      ownership: NamespaceOwnership,
      roleRepo: RoleRepository[F],
      grantRepo: GrantRepository[F],
      permissionRepo: PermissionRepository[F],
      tokenVerifier: AccessTokenVerifier[F],
  ): F[GrantService[F]] = new GrantServiceImpl(
    ownership,
    roleRepo,
    grantRepo,
    permissionRepo,
    tokenVerifier,
  ).pure[F]


private final class GrantServiceImpl[F[_]: MonadThrow: Clock: LoggerFactory](
    ownership: NamespaceOwnership,
    roleRepo: RoleRepository[F],
    grantRepo: GrantRepository[F],
    protected val repo: PermissionRepository[F],
    protected val tokenVerifier: AccessTokenVerifier[F],
) extends GrantService[F]
    with PermissionAuthorization[F]:

  private given Logger[F] = LoggerFactory[F].getLogger

  protected val manageNamespaceIdentity: PermissionId =
    ownership.managePermission.id
  protected val namespaceResourceType: ResourceTypeId =
    ownership.namespaceResourceType.id

  protected val managementDeniedError: ErrorResponse =
    Errors.PermissionManagementDenied

  override def create(
      request: CreateGrantRequest,
      accessToken: String,
  ): F[Either[ErrorResponse, GrantResource]] = (for
    _ <- eitherTLogger.info(s"Role grant create request: $request")
    caller <- authenticate(accessToken)
    target <- parseUserId(request.user)
    identity <- EitherT.fromOption(
      RoleId.decode(request.role),
      Errors.InvalidRole,
    )
    _ <- requireNamespaceManageRights(caller, identity.namespace)
    role <- EitherT.fromOptionF(
      roleRepo.get(identity),
      Errors.RoleNotFound,
    )
    resource <- EitherT.fromOption(
      request.resource.traverse(parseResourceReference),
      Errors.InvalidResourceReference,
    )
    now <- EitherT.right(Clock[F].realTimeInstant)
    grant <- EitherT.fromOption(
      Grant(target, role, resource, now),
      Errors.InvalidResourceReference,
    )
    _ <- EitherT(grantRepo.persist(grant).map {
      case Right(_)                         => ().asRight[ErrorResponse]
      case Left(GrantConstraint.RoleExists) => Errors.RoleNotFound.asLeft
      case Left(GrantConstraint.ResourceTypeExists) =>
        Errors.RoleNotFound.asLeft
    })
  yield toResource(grant)).value
    .handleErrorWith(handleInternal)

  override def get(
      grant: String,
      accessToken: String,
  ): F[Either[ErrorResponse, GrantResource]] = (for
    _ <- eitherTLogger.info(s"Role grant get request: $grant")
    caller <- authenticate(accessToken)
    parts <- EitherT.fromOption(
      GrantId.decode(grant),
      Errors.InvalidGrantId,
    )
    target = parts.user
    identity = parts.role
    _ <- requireSelfOrNamespaceManageRights(caller, target, identity.namespace)
    _ <- EitherT.fromOptionF(roleRepo.get(identity), Errors.RoleNotFound)
    found <- EitherT.fromOptionF(
      grantRepo.get(parts),
      Errors.GrantNotFound,
    )
  yield toResource(found)).value
    .handleErrorWith(handleInternal)

  override def delete(
      grant: String,
      accessToken: String,
  ): F[Either[ErrorResponse, Unit]] = (for
    _ <- eitherTLogger.info(s"Role grant delete request: $grant")
    caller <- authenticate(accessToken)
    parts <- EitherT.fromOption(
      GrantId.decode(grant),
      Errors.InvalidGrantId,
    )
    identity = parts.role
    _ <- requireNamespaceManageRights(caller, identity.namespace)
    revoked <- EitherT.right(grantRepo.revoke(parts))
    _ <- EitherT.cond[F](revoked, (), Errors.RoleNotFound)
  yield ()).value.handleErrorWith(handleInternal)

  override def checkPermission(
      user: String,
      request: CheckPermissionRequest,
      accessToken: String,
  ): F[Either[ErrorResponse, CheckPermissionResponse]] = (for
    _ <- eitherTLogger.info(s"Check permission request: $request")
    caller <- authenticate(accessToken)
    target <- parseUserId(user)
    identity <- EitherT.fromOption(
      PermissionId.decode(request.permission),
      Errors.InvalidPermission,
    )
    _ <- requireSelfOrNamespaceManageRights(caller, target, identity.namespace)
    resource <- EitherT.fromOption(
      request.resource.traverse(parseResourceReference),
      Errors.InvalidResourceReference,
    )
    granted <- EitherT.fromOptionF(
      repo.hasPermission(target, identity, resource),
      Errors.PermissionNotFound,
    )
  yield CheckPermissionResponse(
    user = target.toString,
    permission = request.permission,
    resource = request.resource,
    granted = granted,
  )).value.handleErrorWith(handleInternal)

  /** Fails unless the caller is checking themselves, or holds rights to manage
   *  the role's namespace.
   */
  private def requireSelfOrNamespaceManageRights(
      caller: UserId,
      target: UserId,
      namespace: Namespace,
  ): EitherT[F, ErrorResponse, Unit] =
    if caller == target then EitherT.rightT(())
    else requireNamespaceManageRights(caller, namespace)

  /** Wraps a raw user ID string as a [[UserId]]. */
  private def parseUserId(raw: String): EitherT[F, ErrorResponse, UserId] =
    EitherT.rightT(UserId(raw))

  /** Parses a [[Resource]] out of its application-layer DTO. */
  private def parseResourceReference(
      dto: ResourceReferenceDto,
  ): Option[Resource] =
    for
      resourceType <- ResourceTypeId.decode(dto.resourceType)
      resourceId <- ResourceId(dto.resourceId)
    yield Resource(resourceType, resourceId)

  /** Makes a [[GrantResource]] out of a domain [[Grant]]. */
  private def toResource(grant: Grant): GrantResource =
    val id = grant.id.encoded
    GrantResource(
      name = s"grants/$id",
      user = grant.user.toString,
      role = grant.role.encoded,
      resource = grant.resource.map(ref =>
        ResourceReferenceDto(
          resourceType = ref.resourceType.encoded,
          resourceId = ref.resourceId,
        ),
      ),
      grantedAt = grant.grantedAt.toString,
    )

  /** Logs any error and returns internal error response. */
  private def handleInternal[A](e: Throwable) =
    for _ <- Logger[F].error(e)("Uncaught exception.")
    yield Internal.asLeft[A]
