package org.aulune.rajtigo
package application
package role

import org.aulune.commons.errors.ErrorReason


/** Errors that can occur while managing the `roles` resource.
 *  @param reason machine-readable error name.
 */
enum RoleServiceError(val reason: String) extends ErrorReason(reason):
  /** Given request doesn't satisfy requirements. */
  case InvalidRole extends RoleServiceError("INVALID_ROLE")

  /** A role with the same namespace/name is already registered. */
  case RoleAlreadyExists extends RoleServiceError("ROLE_ALREADY_EXISTS")
