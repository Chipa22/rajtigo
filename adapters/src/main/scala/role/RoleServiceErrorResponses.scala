package org.aulune.rajtigo
package adapters
package role


import application.role.RoleServiceError

import cats.syntax.all.given
import org.aulune.commons.errors.ErrorDetails
import org.aulune.commons.errors.ErrorInfo
import org.aulune.commons.errors.ErrorResponse
import org.aulune.commons.errors.ErrorStatus


/** Error responses for [[role.RoleServiceImpl]]. */
object RoleServiceErrorResponses:
  /** Given namespace/name/description/permissions/applicable resource types
   *  don't satisfy requirements.
   */
  val InvalidRole: ErrorResponse = ErrorResponse(
    status = ErrorStatus.InvalidArgument,
    message = "Given namespace, name, description, permissions, or " +
      "applicable resource types are invalid.",
    details = ErrorDetails(
      info = ErrorInfo(
        reason = RoleServiceError.InvalidRole,
        domain = Domain,
      ).some,
    ),
  )

  /** A role with the same namespace/name is already registered. */
  val RoleAlreadyExists: ErrorResponse = ErrorResponse(
    status = ErrorStatus.AlreadyExists,
    message = "A role with this namespace/name is already registered.",
    details = ErrorDetails(
      info = ErrorInfo(
        reason = RoleServiceError.RoleAlreadyExists,
        domain = Domain,
      ).some,
    ),
  )

  /** Caller doesn't hold rights to manage the role's namespace. See
   *  `NamespaceOwnership`.
   */
  val PermissionManagementDenied: ErrorResponse = ErrorResponse(
    status = ErrorStatus.PermissionDenied,
    message = "Permission denied.",
    details = ErrorDetails(),
  )
