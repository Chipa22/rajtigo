package org.aulune.rajtigo
package adapters
package resource


import domain.resource.ResourceId
import domain.resource.ResourceTypeName

import doobie.Meta


/** [[Meta]] instances for resource objects. */
private[adapters] object ResourceMetas:
  private val stringMeta: Meta[String] = Meta[String]

  given Meta[ResourceTypeName] =
    stringMeta.imap(ResourceTypeName.unsafe)(identity)

  given Meta[ResourceId] = stringMeta.imap(ResourceId.unsafe)(identity)
