package org.aulune.rajtigo
package adapters
package role


import domain.role.RoleName

import doobie.Meta


/** [[Meta]] instances for role objects. */
private[adapters] object RoleMetas:
  given Meta[RoleName] = Meta[String].imap(RoleName.unsafe)(identity)
