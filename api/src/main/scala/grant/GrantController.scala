package org.aulune.rajtigo
package api
package grant


import CirceCodecs.given
import Examples.CheckPermissionRequestExample
import Examples.CheckPermissionResponseExample
import Examples.CreateGrantRequestExample
import Examples.GrantResourceExample
import TapirSchemas.given
import application.grant.CheckPermissionRequest
import application.grant.CheckPermissionResponse
import application.grant.CreateGrantRequest
import application.grant.GrantResource
import application.grant.GrantService
import org.aulune.commons.errors.adapters.circe.ErrorResponseCodecs.given
import org.aulune.commons.errors.adapters.tapir.ErrorResponseSchemas.given
import org.aulune.commons.errors.adapters.tapir.ErrorStatusCodeMapper
import org.aulune.commons.errors.ErrorResponse

import cats.Functor
import cats.syntax.all.given
import sttp.model.StatusCode
import sttp.tapir.json.circe.jsonBody
import sttp.tapir.server.ServerEndpoint
import sttp.tapir.DecodeResult
import sttp.tapir.auth
import sttp.tapir.endpoint
import sttp.tapir.path
import sttp.tapir.statusCode
import sttp.tapir.stringToPath


/** Controller with Tapir endpoints for the `grants` resource.
 *  @param service [[GrantService]] to use.
 *  @tparam F effect type.
 */
final class GrantController[F[_]: Functor](
    service: GrantService[F],
):
  private val tag = "Role grants"
  private val basePath = "grants"

  private val createGrantEndpoint = endpoint.post
    .in(basePath)
    .in(
      jsonBody[CreateGrantRequest]
        .description("User, role, and optional resource to grant.")
        .example(CreateGrantRequestExample),
    )
    .in(auth.bearer[String]())
    .out(
      statusCode(StatusCode.Ok).and(
        jsonBody[GrantResource]
          .description("The granted role grant.")
          .example(GrantResourceExample),
      ),
    )
    .errorOut(statusCode.and(jsonBody[ErrorResponse]))
    .name("CreateGrant")
    .summary(
      "Grant a role to a user. Restricted to callers with rights to " +
        "manage the role's namespace.",
    )
    .tag(tag)
    .serverLogic { case (request, accessToken) =>
      for result <- service.create(request, accessToken)
      yield result.leftMap(ErrorStatusCodeMapper.toApiResponse)
    }

  private val getGrantEndpoint = endpoint.get
    .in(basePath / path[String]("grant"))
    .in(auth.bearer[String]())
    .out(
      statusCode(StatusCode.Ok).and(
        jsonBody[GrantResource]
          .description("The role grant, if the user holds it.")
          .example(GrantResourceExample),
      ),
    )
    .errorOut(statusCode.and(jsonBody[ErrorResponse]))
    .name("GetGrant")
    .summary("Check whether a user was explicitly granted a role.")
    .tag(tag)
    .serverLogic { case (grant, accessToken) =>
      for result <- service.get(grant, accessToken)
      yield result.leftMap(ErrorStatusCodeMapper.toApiResponse)
    }

  private val deleteGrantEndpoint = endpoint.delete
    .in(basePath / path[String]("grant"))
    .in(auth.bearer[String]())
    .out(statusCode(StatusCode.Ok))
    .errorOut(statusCode.and(jsonBody[ErrorResponse]))
    .name("DeleteGrant")
    .summary(
      "Revoke a role grant from a user. Restricted to callers with rights " +
        "to manage the role's namespace.",
    )
    .tag(tag)
    .serverLogic { case (grant, accessToken) =>
      for result <- service.delete(grant, accessToken)
      yield result.leftMap(ErrorStatusCodeMapper.toApiResponse)
    }

  private val checkPermissionSuffix = ":checkPermission"

  private val checkPermissionEndpoint = endpoint.post
    .in("users" / GrantController.userPath(checkPermissionSuffix))
    .attribute(OpenApiDocumentation.CustomMethodSuffix, checkPermissionSuffix)
    .in(
      jsonBody[CheckPermissionRequest]
        .description("Permission (and optional resource) to check.")
        .example(CheckPermissionRequestExample),
    )
    .in(auth.bearer[String]())
    .out(
      statusCode(StatusCode.Ok).and(
        jsonBody[CheckPermissionResponse]
          .description("Result of the check.")
          .example(CheckPermissionResponseExample),
      ),
    )
    .errorOut(statusCode.and(jsonBody[ErrorResponse]))
    .name("CheckPermission")
    .summary(
      "Check whether a user effectively holds a permission, through any " +
        "role they were granted.",
    )
    .tag(tag)
    .serverLogic { case (user, request, accessToken) =>
      for result <- service.checkPermission(user, request, accessToken)
      yield result.leftMap(ErrorStatusCodeMapper.toApiResponse)
    }

  /** Returns Tapir endpoints for the `grants` resource. */
  def endpoints: List[ServerEndpoint[Any, F]] = List(
    createGrantEndpoint,
    getGrantEndpoint,
    deleteGrantEndpoint,
    checkPermissionEndpoint,
  )


object GrantController:
  private def userPath(suffix: String) = path[String]("user")
    .description("The user ID.")
    .mapDecode { segment =>
      val user = segment.stripSuffix(suffix)
      if user.nonEmpty && user != segment then DecodeResult.Value(user)
      else DecodeResult.Mismatch(suffix, segment)
    }(_ + suffix)
