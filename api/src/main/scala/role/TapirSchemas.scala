package org.aulune.rajtigo
package api
package role


import application.role.CreateRoleRequest
import application.role.RoleResource

import sttp.tapir.Schema
import sttp.tapir.generic.Configuration


/** [[Schema]] instances for [[RoleController]]. */
private[role] object TapirSchemas:
  private given Configuration = tapirConfig

  given Schema[CreateRoleRequest] = Schema.derived
  given Schema[RoleResource] = Schema.derived
