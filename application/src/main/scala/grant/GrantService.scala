package org.aulune.rajtigo
package application
package grant

import org.aulune.commons.errors.ErrorResponse


/** Service managing the `grants` resource.
 *  @tparam F effect type.
 */
trait GrantService[F[_]]:
  /** Grants a role to a user.
   *
   *  [[GrantServiceError.InvalidRole]] will be returned if the role isn't
   *  formatted `{namespace}.{name}`.
   *
   *  [[GrantServiceError.InvalidResourceReference]] will be returned if the
   *  resource is malformed, or doesn't match one of the role's applicable
   *  resource types.
   *
   *  [[GrantServiceError.RoleNotFound]] will be returned if the role, or the
   *  resource type it's scoped to, isn't registered.
   *
   *  @param request user, role, and optional resource to grant.
   *  @param accessToken acting caller's access token, used to check they hold
   *    management rights.
   */
  def create(
      request: CreateGrantRequest,
      accessToken: String,
  ): F[Either[ErrorResponse, GrantResource]]

  /** Checks whether a user was explicitly granted a role.
   *
   *  [[GrantServiceError.InvalidGrantId]] will be returned if `grant` isn't a
   *  validly formatted ID.
   *
   *  [[GrantServiceError.GrantNotFound]] will be returned if the role isn't
   *  registered, or the user doesn't hold it.
   *
   *  @param grant ID of the role grant to check for.
   *  @param accessToken acting caller's access token, used to check they hold
   *    namespace-management rights when checking another user.
   */
  def get(
      grant: String,
      accessToken: String,
  ): F[Either[ErrorResponse, GrantResource]]

  /** Revokes a role grant from a user.
   *
   *  See [[create]] for the error conditions, except
   *  [[GrantServiceError.GrantNotFound]] is never returned: revoking a grant
   *  the user doesn't hold succeeds.
   *
   *  @param grant ID of the role grant to revoke.
   *  @param accessToken acting caller's access token, used to check they hold
   *    management rights.
   *  @note This method is idempotent.
   */
  def delete(
      grant: String,
      accessToken: String,
  ): F[Either[ErrorResponse, Unit]]

  /** Checks whether a user effectively holds a permission, through any role
   *  they were granted.
   *
   *  [[GrantServiceError.InvalidUserId]] will be returned if the target user ID
   *  is invalid.
   *
   *  [[GrantServiceError.InvalidPermission]] will be returned if the permission
   *  isn't formatted `{namespace}.{name}`.
   *
   *  [[GrantServiceError.InvalidResourceReference]] will be returned if the
   *  resource is malformed.
   *
   *  [[GrantServiceError.PermissionNotFound]] will be returned if the
   *  permission isn't registered.
   *
   *  @param user ID of the user to check.
   *  @param request permission (and optional resource) to check.
   *  @param accessToken acting caller's access token, used to check they hold
   *    namespace-management rights when checking another user.
   */
  def checkPermission(
      user: String,
      request: CheckPermissionRequest,
      accessToken: String,
  ): F[Either[ErrorResponse, CheckPermissionResponse]]
