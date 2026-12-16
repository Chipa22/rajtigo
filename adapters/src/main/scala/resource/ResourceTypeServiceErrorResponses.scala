package org.aulune.rajtigo
package adapters
package resource


import application.resource.ResourceTypeServiceError

import cats.syntax.all.given
import org.aulune.commons.errors.ErrorDetails
import org.aulune.commons.errors.ErrorInfo
import org.aulune.commons.errors.ErrorResponse
import org.aulune.commons.errors.ErrorStatus


/** Error responses for [[resource.ResourceTypeServiceImpl]]. */
object ResourceTypeServiceErrorResponses:
  /** Given namespace/name/description doesn't satisfy requirements. */
  val InvalidResourceType: ErrorResponse = ErrorResponse(
    status = ErrorStatus.InvalidArgument,
    message = "Given namespace, name, or description is invalid.",
    details = ErrorDetails(
      info = ErrorInfo(
        reason = ResourceTypeServiceError.InvalidResourceType,
        domain = Domain,
      ).some,
    ),
  )

  /** A resource type with the same namespace/name is already registered. */
  val ResourceTypeAlreadyExists: ErrorResponse = ErrorResponse(
    status = ErrorStatus.AlreadyExists,
    message = "A resource type with this namespace/name is already registered.",
    details = ErrorDetails(
      info = ErrorInfo(
        reason = ResourceTypeServiceError.ResourceTypeAlreadyExists,
        domain = Domain,
      ).some,
    ),
  )

  /** Caller doesn't hold rights to manage the given namespace's resource types.
   *  See `NamespaceOwnership`.
   */
  val PermissionManagementDenied: ErrorResponse = ErrorResponse(
    status = ErrorStatus.PermissionDenied,
    message = "Permission denied.",
    details = ErrorDetails(),
  )
