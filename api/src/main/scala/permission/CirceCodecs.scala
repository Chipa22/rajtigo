package org.aulune.rajtigo
package api
package permission


import io.circe.generic.extras.Configuration
import io.circe.generic.extras.semiauto.deriveConfiguredDecoder
import io.circe.generic.extras.semiauto.deriveConfiguredEncoder
import io.circe.Decoder
import io.circe.Encoder
import application.permission.CreatePermissionRequest
import application.permission.PermissionResource


/** [[Decoder]] and [[Encoder]] instances for [[PermissionController]]. */
private[permission] object CirceCodecs:
  private given Configuration = baseConfig

  given Encoder[CreatePermissionRequest] = deriveConfiguredEncoder
  given Decoder[CreatePermissionRequest] = deriveConfiguredDecoder

  given Encoder[PermissionResource] = deriveConfiguredEncoder
  given Decoder[PermissionResource] = deriveConfiguredDecoder
