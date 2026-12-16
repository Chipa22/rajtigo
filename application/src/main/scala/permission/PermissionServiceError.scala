package org.aulune.rajtigo
package application
package permission

import org.aulune.commons.errors.ErrorReason


/** Errors that can occur while managing the `permissions` resource.
 *  @param reason machine-readable error name.
 */
enum PermissionServiceError(val reason: String) extends ErrorReason(reason):
  /** Given request doesn't satisfy requirements. */
  case InvalidPermission extends PermissionServiceError("INVALID_PERMISSION")

  /** A permission with the same namespace/name is already registered. */
  case PermissionAlreadyExists
      extends PermissionServiceError("PERMISSION_ALREADY_EXISTS")
