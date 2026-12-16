package org.aulune.rajtigo
package api
package grant


import application.grant.CheckPermissionRequest
import application.grant.CheckPermissionResponse
import application.grant.CreateGrantRequest
import application.grant.ResourceReference
import application.grant.GrantResource

import sttp.tapir.Schema
import sttp.tapir.generic.Configuration


private[grant] object TapirSchemas:
  private given Configuration = tapirConfig

  given Schema[ResourceReference] = Schema
    .derived[ResourceReference]
    .modify(_.resourceId)(
      _.description(
        "A string of 1–63 digits or a lowercase ASCII ID of 1–63 characters " +
          "starting with a letter and ending with a letter or digit. " +
          "Interior hyphens are allowed. IDs made only of lowercase ASCII " +
          "letters and underscores are also accepted.",
      ),
    )
  given Schema[CreateGrantRequest] = Schema.derived
  given Schema[GrantResource] = Schema.derived
  given Schema[CheckPermissionRequest] = Schema.derived
  given Schema[CheckPermissionResponse] = Schema.derived
