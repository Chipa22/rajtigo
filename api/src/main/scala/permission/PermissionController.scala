package org.aulune.rajtigo
package api
package permission


import CirceCodecs.given
import Examples.CreatePermissionRequestExample
import Examples.PermissionResourceExample
import TapirSchemas.given
import application.permission.CreatePermissionRequest
import application.permission.PermissionResource
import application.permission.PermissionService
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


/** Controller with Tapir endpoints for the `permissions` resource.
 *  @param service [[PermissionService]] to use.
 *  @tparam F effect type.
 */
final class PermissionController[F[_]: Functor](
    service: PermissionService[F],
):
  private val collection = "permissions"
  private val tag = "Permissions"

  private val createPermissionEndpoint = endpoint.post
    .in(collection)
    .in(
      jsonBody[CreatePermissionRequest]
        .description("Permission details.")
        .example(CreatePermissionRequestExample),
    )
    .in(auth.bearer[String]())
    .out(
      statusCode(StatusCode.Ok).and(
        jsonBody[PermissionResource]
          .description("Registered permission.")
          .example(PermissionResourceExample),
      ),
    )
    .errorOut(statusCode.and(jsonBody[ErrorResponse]))
    .name("CreatePermission")
    .summary(
      "Register a permission. Fails if one with the same namespace/name " +
        "already exists. Restricted to callers with permission-management " +
        "rights.",
    )
    .tag(tag)
    .serverLogic { case (request, accessToken) =>
      for result <- service.create(request, accessToken)
      yield result.leftMap(ErrorStatusCodeMapper.toApiResponse)
    }

  /** Returns Tapir endpoints for the `permissions` resource. */
  def endpoints: List[ServerEndpoint[Any, F]] = List(createPermissionEndpoint)
