package org.aulune.rajtigo
package adapters


import domain.permission.PermissionId
import domain.permission.PermissionRepository
import domain.resource.ResourceId
import domain.resource.Resource
import domain.resource.ResourceTypeId
import domain.Namespace
import domain.UserId

import cats.data.EitherT
import cats.syntax.all.given
import cats.MonadThrow
import org.aulune.commons.errors.ErrorResponse


/** Shared authentication/authorization logic for services gated behind
 *  namespace-management rights. See [[NamespaceOwnership]].
 *
 *  @tparam F effect type.
 */
private[adapters] trait PermissionAuthorization[F[_]: MonadThrow]:
  protected def repo: PermissionRepository[F]
  protected def tokenVerifier: AccessTokenVerifier[F]
  protected def manageNamespaceIdentity: PermissionId
  protected def namespaceResourceType: ResourceTypeId
  protected def managementDeniedError: ErrorResponse

  /** Decodes an access token into the caller's ID. */
  protected def authenticate(
      token: String,
  ): EitherT[F, ErrorResponse, UserId] =
    EitherT.fromOptionF(tokenVerifier.decode(token), Unauthenticated)

  /** Fails unless the caller holds rights to manage the given namespace. */
  protected def requireNamespaceManageRights(
      caller: UserId,
      namespace: Namespace,
  ): EitherT[F, ErrorResponse, Unit] =
    for
      canManage <- EitherT.right[ErrorResponse](
        managesNamespace(caller, namespace),
      )
      _ <- EitherT.cond[F](canManage, (), managementDeniedError)
    yield ()

  /** Checks if given user holds rights to manage the given namespace. */
  protected def managesNamespace(
      user: UserId,
      namespace: Namespace,
  ): F[Boolean] =
    val resource = Resource(namespaceResourceType, ResourceId.unsafe(namespace))
    repo
      .hasPermission(user, manageNamespaceIdentity, Some(resource))
      .map(_.getOrElse(false))
