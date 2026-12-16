package org.aulune.rajtigo
package api


import io.circe.generic.extras.Configuration
import sttp.tapir.generic.Configuration as TapirConfiguration


/** Circe configuration for API. */
private[api] given baseConfig: Configuration =
  Configuration.default.withSnakeCaseMemberNames


private[api] val tapirConfig: TapirConfiguration = TapirConfiguration.default
  .copy(toEncodedName = baseConfig.transformMemberNames)
