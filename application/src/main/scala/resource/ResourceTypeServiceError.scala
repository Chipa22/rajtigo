package org.aulune.rajtigo
package application
package resource

import org.aulune.commons.errors.ErrorReason


/** Errors that can occur while managing the `resourceTypes` resource.
 *  @param reason machine-readable error name.
 */
enum ResourceTypeServiceError(val reason: String) extends ErrorReason(reason):
  /** Given request doesn't satisfy requirements. */
  case InvalidResourceType
      extends ResourceTypeServiceError("INVALID_RESOURCE_TYPE")

  /** A resource type with the same namespace/name is already registered. */
  case ResourceTypeAlreadyExists
      extends ResourceTypeServiceError("RESOURCE_TYPE_ALREADY_EXISTS")
