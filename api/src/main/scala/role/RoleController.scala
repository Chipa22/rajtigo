package org.aulune.rajtigo
package api
package role


import CirceCodecs.given
import Examples.CreateRoleRequestExample
import Examples.RoleResourceExample
import TapirSchemas.given
import application.role.CreateRoleRequest
import application.role.RoleResource
import application.role.RoleService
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


/** Controller with Tapir endpoints for the `roles` resource.
 *  @param service [[RoleService]] to use.
 *  @tparam F effect type.
 */
final class RoleController[F[_]: Functor](
    service: RoleService[F],
):
  private val collection = "roles"
  private val tag = "Roles"

  private val createRoleEndpoint = endpoint.post
    .in(collection)
    .in(
      jsonBody[CreateRoleRequest]
        .description("Role details.")
        .example(CreateRoleRequestExample),
    )
    .in(auth.bearer[String]())
    .out(
      statusCode(StatusCode.Ok).and(
        jsonBody[RoleResource]
          .description("Registered role.")
          .example(RoleResourceExample),
      ),
    )
    .errorOut(statusCode.and(jsonBody[ErrorResponse]))
    .name("CreateRole")
    .summary(
      "Register a role. Fails if one with the same namespace/name already " +
        "exists. Restricted to callers with permission-management rights.",
    )
    .tag(tag)
    .serverLogic { case (request, accessToken) =>
      for result <- service.create(request, accessToken)
      yield result.leftMap(ErrorStatusCodeMapper.toApiResponse)
    }

  /** Returns Tapir endpoints for the `roles` resource. */
  def endpoints: List[ServerEndpoint[Any, F]] = List(createRoleEndpoint)
