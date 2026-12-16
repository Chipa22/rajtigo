package org.aulune.rajtigo
package adapters
package permission


import domain.permission.PermissionName

import doobie.Meta
import org.aulune.rajtigo.domain.Namespace
import org.aulune.rajtigo.domain.Description


/** [[Meta]] instances for permission objects. */
private[adapters] object PermissionMetas:
  given Meta[Namespace] = Meta[String]
    .imap(Namespace.unsafe)(identity)

  given Meta[PermissionName] = Meta[String]
    .imap(PermissionName.unsafe)(identity)

  given Meta[Description] = Meta[String]
    .imap(Description.unsafe)(identity)
