package org.aulune.rajtigo
package api
package grant


import io.circe.generic.extras.Configuration
import io.circe.generic.extras.semiauto.deriveConfiguredDecoder
import io.circe.generic.extras.semiauto.deriveConfiguredEncoder
import io.circe.Decoder
import io.circe.Encoder
import application.grant.CheckPermissionRequest
import application.grant.CheckPermissionResponse
import application.grant.CreateGrantRequest
import application.grant.ResourceReference
import application.grant.GrantResource


/** [[Decoder]] and [[Encoder]] instances for [[GrantController]]. */
private[grant] object CirceCodecs:
  private given Configuration = baseConfig

  given Encoder[ResourceReference] = deriveConfiguredEncoder
  given Decoder[ResourceReference] = deriveConfiguredDecoder

  given Encoder[CreateGrantRequest] = deriveConfiguredEncoder
  given Decoder[CreateGrantRequest] = deriveConfiguredDecoder

  given Encoder[GrantResource] = deriveConfiguredEncoder
  given Decoder[GrantResource] = deriveConfiguredDecoder

  given Encoder[CheckPermissionRequest] = deriveConfiguredEncoder
  given Decoder[CheckPermissionRequest] = deriveConfiguredDecoder

  given Encoder[CheckPermissionResponse] = deriveConfiguredEncoder
  given Decoder[CheckPermissionResponse] = deriveConfiguredDecoder
