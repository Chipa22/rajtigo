package org.aulune.rajtigo
package application
package permission

import org.aulune.commons.errors.ErrorResponse


/** Service managing the `permissions` resource.
 *
 *  Grants of permissions to users are managed separately, see
 *  `PermissionGrantService`.
 *
 *  @tparam F effect type.
 */
trait PermissionService[F[_]]:
  /** Registers a permission.
   *
   *  [[PermissionServiceError.InvalidPermission]] will be returned if the given
   *  request doesn't satisfy requirements.
   *
   *  [[PermissionServiceError.PermissionAlreadyExists]] will be returned if a
   *  permission with the same namespace/name is already registered.
   *
   *  @param request request with permission details.
   *  @param accessToken caller's access token, used to check they hold
   *    management rights.
   */
  def create(
      request: CreatePermissionRequest,
      accessToken: String,
  ): F[Either[ErrorResponse, PermissionResource]]
