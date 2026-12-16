package org.aulune.rajtigo
package api
package resource


import io.circe.generic.extras.Configuration
import io.circe.generic.extras.semiauto.deriveConfiguredDecoder
import io.circe.generic.extras.semiauto.deriveConfiguredEncoder
import io.circe.Decoder
import io.circe.Encoder
import application.resource.CreateResourceTypeRequest
import application.resource.ResourceTypeResource


/** [[Decoder]] and [[Encoder]] instances for [[ResourceTypeController]]. */
private[resource] object CirceCodecs:
  private given Configuration = baseConfig

  given Encoder[CreateResourceTypeRequest] = deriveConfiguredEncoder
  given Decoder[CreateResourceTypeRequest] = deriveConfiguredDecoder

  given Encoder[ResourceTypeResource] = deriveConfiguredEncoder
  given Decoder[ResourceTypeResource] = deriveConfiguredDecoder
