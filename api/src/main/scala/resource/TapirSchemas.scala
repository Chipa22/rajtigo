package org.aulune.rajtigo
package api
package resource


import application.resource.CreateResourceTypeRequest
import application.resource.ResourceTypeResource

import sttp.tapir.Schema
import sttp.tapir.generic.Configuration


/** [[Schema]] instances for [[ResourceTypeController]]. */
private[resource] object TapirSchemas:
  private given Configuration = tapirConfig

  given Schema[CreateResourceTypeRequest] = Schema.derived
  given Schema[ResourceTypeResource] = Schema.derived
