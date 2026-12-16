package org.aulune.rajtigo
package adapters
package resource


import application.resource.CreateResourceTypeRequest
import application.resource.ResourceTypeResource
import application.resource.ResourceTypeService
import domain.permission.PermissionId
import domain.permission.PermissionRepository
import domain.resource.ResourceType
import domain.resource.ResourceTypeConstraint
import domain.resource.ResourceTypeId
import domain.resource.ResourceTypeName
import domain.resource.ResourceTypeRepository
import domain.Namespace
import domain.Description

import cats.MonadThrow
import cats.data.EitherT
import cats.syntax.all.given
import org.aulune.commons.errors.ErrorResponse
import org.typelevel.log4cats.Logger.eitherTLogger
import org.typelevel.log4cats.Logger
import org.typelevel.log4cats.LoggerFactory


/** [[ResourceTypeService]] implementation. */
object ResourceTypeServiceImpl:
  /** Builds an instance.
   *  @param ownership reserved namespace-ownership identities.
   *  @param resourceTypeRepo [[ResourceTypeRepository]] implementation.
   *  @param permissionRepo [[PermissionRepository]] implementation, used to
   *    check the caller's namespace-management rights.
   *  @param tokenVerifier verifies callers' access tokens.
   *  @tparam F effect type.
   */
  def build[F[_]: MonadThrow: LoggerFactory](
      ownership: NamespaceOwnership,
      resourceTypeRepo: ResourceTypeRepository[F],
      permissionRepo: PermissionRepository[F],
      tokenVerifier: AccessTokenVerifier[F],
  ): F[ResourceTypeService[F]] = new ResourceTypeServiceImpl(
    ownership,
    resourceTypeRepo,
    permissionRepo,
    tokenVerifier,
  ).pure[F]


private final class ResourceTypeServiceImpl[F[_]: MonadThrow: LoggerFactory](
    ownership: NamespaceOwnership,
    resourceTypeRepo: ResourceTypeRepository[F],
    protected val repo: PermissionRepository[F],
    protected val tokenVerifier: AccessTokenVerifier[F],
) extends ResourceTypeService[F]
    with PermissionAuthorization[F]:

  private given Logger[F] = LoggerFactory[F].getLogger

  protected val manageNamespaceIdentity: PermissionId =
    ownership.managePermission.id
  protected val namespaceResourceType: ResourceTypeId =
    ownership.namespaceResourceType.id

  protected val managementDeniedError: ErrorResponse =
    ResourceTypeServiceErrorResponses.PermissionManagementDenied

  override def create(
      request: CreateResourceTypeRequest,
      accessToken: String,
  ): F[Either[ErrorResponse, ResourceTypeResource]] = (for
    _ <- eitherTLogger.info(s"Resource type create request: $request")
    caller <- authenticate(accessToken)
    namespace <- EitherT.fromOption(
      Namespace(request.namespace),
      ResourceTypeServiceErrorResponses.InvalidResourceType,
    )
    _ <- requireNamespaceManageRights(caller, namespace)
    resourceType <- EitherT.fromOption(
      makeResourceType(request, namespace),
      ResourceTypeServiceErrorResponses.InvalidResourceType,
    )
    result <- EitherT(resourceTypeRepo.persist(resourceType).map {
      case Right(rt) => rt.asRight[ErrorResponse]
      case Left(ResourceTypeConstraint.UniqueIdentity) =>
        ResourceTypeServiceErrorResponses.ResourceTypeAlreadyExists.asLeft
    })
  yield toResource(result)).value.handleErrorWith(handleInternal)

  /** Parses a resource type out of a request, given its already-parsed
   *  namespace.
   */
  private def makeResourceType(
      request: CreateResourceTypeRequest,
      namespace: Namespace,
  ): Option[ResourceType] =
    for
      nm <- ResourceTypeName(request.name)
      desc <- Description(request.description)
      resourceType <-
        ResourceType(namespace = namespace, name = nm, description = desc)
    yield resourceType

  /** Makes a [[ResourceTypeResource]] out of a domain [[ResourceType]]. */
  private def toResource(rt: ResourceType): ResourceTypeResource =
    ResourceTypeResource(
      namespace = rt.namespace,
      name = rt.name,
      description = rt.description,
    )

  /** Logs any error and returns internal error response. */
  private def handleInternal[A](e: Throwable) =
    for _ <- Logger[F].error(e)("Uncaught exception.")
    yield Internal.asLeft[A]
