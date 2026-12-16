package org.aulune.rajtigo
package adapters
package permission


import application.permission.PermissionServiceError

import cats.syntax.all.given
import org.aulune.commons.errors.ErrorDetails
import org.aulune.commons.errors.ErrorInfo
import org.aulune.commons.errors.ErrorResponse
import org.aulune.commons.errors.ErrorStatus


/** Error responses for [[permission.PermissionServiceImpl]]. */
object PermissionServiceErrorResponses:
  /** Given namespace/name/description/applicable resource types don't satisfy
   *  requirements.
   */
  val InvalidPermission: ErrorResponse = ErrorResponse(
    status = ErrorStatus.InvalidArgument,
    message = "Given namespace, name, description, or applicable resource " +
      "types are invalid.",
    details = ErrorDetails(
      info = ErrorInfo(
        reason = PermissionServiceError.InvalidPermission,
        domain = Domain,
      ).some,
    ),
  )

  /** A permission with the same namespace/name is already registered. */
  val PermissionAlreadyExists: ErrorResponse = ErrorResponse(
    status = ErrorStatus.AlreadyExists,
    message = "A permission with this namespace/name is already registered.",
    details = ErrorDetails(
      info = ErrorInfo(
        reason = PermissionServiceError.PermissionAlreadyExists,
        domain = Domain,
      ).some,
    ),
  )

  /** Caller doesn't hold rights to manage the given namespace's permissions.
   *  See `NamespaceOwnership`.
   */
  val PermissionManagementDenied: ErrorResponse = ErrorResponse(
    status = ErrorStatus.PermissionDenied,
    message = "Permission denied.",
    details = ErrorDetails(),
  )
