package org.aulune.rajtigo
package api
package permission


import application.permission.CreatePermissionRequest
import application.permission.PermissionResource

import sttp.tapir.Schema
import sttp.tapir.generic.Configuration


/** [[Schema]] instances for [[PermissionController]]. */
private[permission] object TapirSchemas:
  private given Configuration = tapirConfig

  given Schema[CreatePermissionRequest] = Schema.derived
  given Schema[PermissionResource] = Schema.derived
