package org.aulune.rajtigo
package api
package role


import io.circe.generic.extras.Configuration
import io.circe.generic.extras.semiauto.deriveConfiguredDecoder
import io.circe.generic.extras.semiauto.deriveConfiguredEncoder
import io.circe.Decoder
import io.circe.Encoder
import application.role.CreateRoleRequest
import application.role.RoleResource


/** [[Decoder]] and [[Encoder]] instances for [[RoleController]]. */
private[role] object CirceCodecs:
  private given Configuration = baseConfig

  given Encoder[CreateRoleRequest] = deriveConfiguredEncoder
  given Decoder[CreateRoleRequest] = deriveConfiguredDecoder

  given Encoder[RoleResource] = deriveConfiguredEncoder
  given Decoder[RoleResource] = deriveConfiguredDecoder
