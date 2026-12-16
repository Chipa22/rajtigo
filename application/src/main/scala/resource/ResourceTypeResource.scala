package org.aulune.rajtigo
package application
package resource


/** Representation of a registered resource type.
 *  @param namespace namespace of the owning service.
 *  @param name resource type name.
 *  @param description human-readable description.
 */
final case class ResourceTypeResource(
    namespace: String,
    name: String,
    description: String,
)
