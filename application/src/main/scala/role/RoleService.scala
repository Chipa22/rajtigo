package org.aulune.rajtigo
package application
package role

import org.aulune.commons.errors.ErrorResponse


/** Service managing the `roles` resource.
 *  @tparam F effect type.
 */
trait RoleService[F[_]]:
  /** Registers a role.
   *
   *  [[RoleServiceError.InvalidRole]] will be returned if the given request
   *  doesn't satisfy requirements.
   *
   *  [[RoleServiceError.RoleAlreadyExists]] will be returned if a role with the
   *  same namespace/name is already registered.
   *
   *  @param request request with role details.
   *  @param accessToken caller's access token, used to check they hold
   *    management rights.
   */
  def create(
      request: CreateRoleRequest,
      accessToken: String,
  ): F[Either[ErrorResponse, RoleResource]]
