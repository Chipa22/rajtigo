package org.aulune.rajtigo
package api
package resource


import CirceCodecs.given
import Examples.CreateResourceTypeRequestExample
import Examples.ResourceTypeResourceExample
import TapirSchemas.given
import application.resource.CreateResourceTypeRequest
import application.resource.ResourceTypeResource
import application.resource.ResourceTypeService
import org.aulune.commons.errors.adapters.circe.ErrorResponseCodecs.given
import org.aulune.commons.errors.adapters.tapir.ErrorResponseSchemas.given
import org.aulune.commons.errors.adapters.tapir.ErrorStatusCodeMapper
import org.aulune.commons.errors.ErrorResponse

import cats.Functor
import cats.syntax.all.given
import sttp.model.StatusCode
import sttp.tapir.json.circe.jsonBody
import sttp.tapir.server.ServerEndpoint
import sttp.tapir.auth
import sttp.tapir.endpoint
import sttp.tapir.statusCode
import sttp.tapir.stringToPath


/** Controller with Tapir endpoints for the `resourceTypes` resource.
 *  @param service [[ResourceTypeService]] to use.
 *  @tparam F effect type.
 */
final class ResourceTypeController[F[_]: Functor](
    service: ResourceTypeService[F],
):
  private val collection = "resourceTypes"
  private val tag = "Resource types"

  private val createResourceTypeEndpoint = endpoint.post
    .in(collection)
    .in(
      jsonBody[CreateResourceTypeRequest]
        .description("Resource type details.")
        .example(CreateResourceTypeRequestExample),
    )
    .in(auth.bearer[String]())
    .out(
      statusCode(StatusCode.Ok).and(
        jsonBody[ResourceTypeResource]
          .description("Registered resource type.")
          .example(ResourceTypeResourceExample),
      ),
    )
    .errorOut(statusCode.and(jsonBody[ErrorResponse]))
    .name("CreateResourceType")
    .summary(
      "Register a resource type. Fails if one with the same namespace/name " +
        "already exists. Restricted to callers with permission-management " +
        "rights.",
    )
    .tag(tag)
    .serverLogic { case (request, accessToken) =>
      for result <- service.create(request, accessToken)
      yield result.leftMap(ErrorStatusCodeMapper.toApiResponse)
    }

  /** Returns Tapir endpoints for the `resourceTypes` resource. */
  def endpoints: List[ServerEndpoint[Any, F]] = List(
    createResourceTypeEndpoint,
  )
