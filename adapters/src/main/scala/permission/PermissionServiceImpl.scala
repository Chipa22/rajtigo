package org.aulune.rajtigo
package adapters
package permission


import application.permission.CreatePermissionRequest
import application.permission.PermissionResource
import application.permission.PermissionService
import domain.permission.Permission
import domain.permission.PermissionConstraint
import domain.permission.PermissionId
import domain.permission.PermissionName
import domain.permission.PermissionRepository
import domain.resource.ResourceTypeId
import domain.Namespace
import domain.Description

import cats.MonadThrow
import cats.data.EitherT
import cats.syntax.all.given
import org.aulune.commons.errors.ErrorResponse
import org.typelevel.log4cats.Logger.eitherTLogger
import org.typelevel.log4cats.Logger
import org.typelevel.log4cats.LoggerFactory


/** [[PermissionService]] implementation. */
object PermissionServiceImpl:
  /** Builds an instance.
   *  @param ownership reserved namespace-ownership identities.
   *  @param repo [[PermissionRepository]] implementation.
   *  @param tokenVerifier verifies callers' access tokens.
   *  @tparam F effect type.
   */
  def build[F[_]: MonadThrow: LoggerFactory](
      ownership: NamespaceOwnership,
      repo: PermissionRepository[F],
      tokenVerifier: AccessTokenVerifier[F],
  ): F[PermissionService[F]] =
    new PermissionServiceImpl(ownership, repo, tokenVerifier).pure[F]


private final class PermissionServiceImpl[F[_]: MonadThrow: LoggerFactory](
    ownership: NamespaceOwnership,
    protected val repo: PermissionRepository[F],
    protected val tokenVerifier: AccessTokenVerifier[F],
) extends PermissionService[F]
    with PermissionAuthorization[F]:

  private given Logger[F] = LoggerFactory[F].getLogger

  protected val manageNamespaceIdentity: PermissionId =
    ownership.managePermission.id
  protected val namespaceResourceType: ResourceTypeId =
    ownership.namespaceResourceType.id

  protected val managementDeniedError: ErrorResponse =
    PermissionServiceErrorResponses.PermissionManagementDenied

  override def create(
      request: CreatePermissionRequest,
      accessToken: String,
  ): F[Either[ErrorResponse, PermissionResource]] = (for
    _ <- eitherTLogger.info(s"Permission create request: $request")
    caller <- authenticate(accessToken)
    namespace <- EitherT.fromOption(
      Namespace(request.namespace),
      PermissionServiceErrorResponses.InvalidPermission,
    )
    _ <- requireNamespaceManageRights(caller, namespace)
    permission <- EitherT.fromOption(
      makePermission(request, namespace),
      PermissionServiceErrorResponses.InvalidPermission,
    )
    result <- EitherT(repo.persist(permission).map {
      case Right(p)                                  => p.asRight[ErrorResponse]
      case Left(PermissionConstraint.UniqueIdentity) =>
        PermissionServiceErrorResponses.PermissionAlreadyExists.asLeft
    })
  yield toResource(result)).value.handleErrorWith(handleInternal)

  /** Parses a permission out of a request, given its already-parsed namespace. */
  private def makePermission(
      request: CreatePermissionRequest,
      namespace: Namespace,
  ): Option[Permission] =
    for
      nm <- PermissionName(request.name)
      desc <- Description(request.description)
      resourceTypes <- request.resourceTypes.toList
        .traverse(ResourceTypeId.decode)
      permission <- Permission(
        namespace = namespace,
        name = nm,
        description = desc,
        resourceTypes = resourceTypes.toSet,
      )
    yield permission

  /** Makes a [[PermissionResource]] out of a domain [[Permission]]. */
  private def toResource(p: Permission): PermissionResource =
    PermissionResource(
      namespace = p.namespace,
      name = p.name,
      description = p.description,
      resourceTypes = p.resourceTypes.toSeq.map(_.encoded),
    )

  /** Logs any error and returns internal error response. */
  private def handleInternal[A](e: Throwable) =
    for _ <- Logger[F].error(e)("Uncaught exception.")
    yield Internal.asLeft[A]
