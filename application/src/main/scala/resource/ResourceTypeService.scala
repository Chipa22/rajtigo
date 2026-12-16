package org.aulune.rajtigo
package application
package resource

import org.aulune.commons.errors.ErrorResponse


/** Service managing the `resourceTypes` resource.
 *  @tparam F effect type.
 */
trait ResourceTypeService[F[_]]:
  /** Registers a resource type.
   *
   *  [[ResourceTypeServiceError.InvalidResourceType]] will be returned if the
   *  given request doesn't satisfy requirements.
   *
   *  [[ResourceTypeServiceError.ResourceTypeAlreadyExists]] will be returned if
   *  a resource type with the same namespace/name is already registered.
   *
   *  @param request request with resource type details.
   *  @param accessToken caller's access token, used to check they hold
   *    management rights.
   */
  def create(
      request: CreateResourceTypeRequest,
      accessToken: String,
  ): F[Either[ErrorResponse, ResourceTypeResource]]
