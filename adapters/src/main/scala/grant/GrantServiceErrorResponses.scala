package org.aulune.rajtigo
package adapters
package grant


import application.grant.GrantServiceError

import cats.syntax.all.given
import org.aulune.commons.errors.ErrorDetails
import org.aulune.commons.errors.ErrorInfo
import org.aulune.commons.errors.ErrorResponse
import org.aulune.commons.errors.ErrorStatus


/** Error responses for [[grant.GrantServiceImpl]]. */
object GrantServiceErrorResponses:
  /** Given role isn't formatted `{namespace}.{name}`. */
  val InvalidRole: ErrorResponse = ErrorResponse(
    status = ErrorStatus.InvalidArgument,
    message = "Given role is not formatted `{namespace}.{name}`.",
    details = ErrorDetails(
      info = ErrorInfo(
        reason = GrantServiceError.InvalidRole,
        domain = Domain,
      ).some,
    ),
  )

  /** Given permission isn't formatted `{namespace}.{name}`. */
  val InvalidPermission: ErrorResponse = ErrorResponse(
    status = ErrorStatus.InvalidArgument,
    message = "Given permission is not formatted `{namespace}.{name}`.",
    details = ErrorDetails(
      info = ErrorInfo(
        reason = GrantServiceError.InvalidPermission,
        domain = Domain,
      ).some,
    ),
  )

  /** Given resource is malformed, or doesn't match one of the role's applicable
   *  resource types.
   */
  val InvalidResourceReference: ErrorResponse = ErrorResponse(
    status = ErrorStatus.InvalidArgument,
    message = "Given resource is invalid for the given role.",
    details = ErrorDetails(
      info = ErrorInfo(
        reason = GrantServiceError.InvalidResourceReference,
        domain = Domain,
      ).some,
    ),
  )

  /** Given role grant ID isn't validly formatted. */
  val InvalidGrantId: ErrorResponse = ErrorResponse(
    status = ErrorStatus.InvalidArgument,
    message = "Given role grant ID is not validly formatted.",
    details = ErrorDetails(
      info = ErrorInfo(
        reason = GrantServiceError.InvalidGrantId,
        domain = Domain,
      ).some,
    ),
  )

  /** No role is registered with the given namespace/name, or its resource type
   *  isn't registered.
   */
  val RoleNotFound: ErrorResponse = ErrorResponse(
    status = ErrorStatus.NotFound,
    message = "No role is registered with the given namespace/name.",
    details = ErrorDetails(
      info = ErrorInfo(
        reason = GrantServiceError.RoleNotFound,
        domain = Domain,
      ).some,
    ),
  )

  /** No permission is registered with the given namespace/name. */
  val PermissionNotFound: ErrorResponse = ErrorResponse(
    status = ErrorStatus.NotFound,
    message = "No permission is registered with the given namespace/name.",
    details = ErrorDetails(
      info = ErrorInfo(
        reason = GrantServiceError.PermissionNotFound,
        domain = Domain,
      ).some,
    ),
  )

  /** The user doesn't hold the given role grant. */
  val GrantNotFound: ErrorResponse = ErrorResponse(
    status = ErrorStatus.NotFound,
    message = "The user doesn't hold the given role grant.",
    details = ErrorDetails(
      info = ErrorInfo(
        reason = GrantServiceError.GrantNotFound,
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
