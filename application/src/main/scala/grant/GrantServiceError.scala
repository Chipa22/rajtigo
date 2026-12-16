package org.aulune.rajtigo
package application
package grant

import org.aulune.commons.errors.ErrorReason


/** Errors that can occur while managing the `grants` resource.
 *  @param reason machine-readable error name.
 */
enum GrantServiceError(val reason: String) extends ErrorReason(reason):
  /** Given role isn't formatted `{namespace}.{name}`. */
  case InvalidRole extends GrantServiceError("INVALID_ROLE")

  /** Given permission isn't formatted `{namespace}.{name}`. */
  case InvalidPermission extends GrantServiceError("INVALID_PERMISSION")

  /** Given resource is malformed, or doesn't match one of the role's applicable
   *  resource types.
   */
  case InvalidResourceReference
      extends GrantServiceError("INVALID_RESOURCE_REFERENCE")

  /** Given role grant ID isn't validly formatted. */
  case InvalidGrantId extends GrantServiceError("INVALID_GRANT_ID")

  /** No role is registered with the given namespace/name, or its resource type
   *  isn't registered.
   */
  case RoleNotFound extends GrantServiceError("ROLE_NOT_FOUND")

  /** No permission is registered with the given namespace/name. */
  case PermissionNotFound extends GrantServiceError("PERMISSION_NOT_FOUND")

  /** The user doesn't hold the given role grant. */
  case GrantNotFound extends GrantServiceError("GRANT_NOT_FOUND")
