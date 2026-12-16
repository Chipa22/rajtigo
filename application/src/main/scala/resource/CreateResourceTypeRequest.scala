package org.aulune.rajtigo
package application
package resource


/** Request to register a resource type.
 *  @param namespace namespace of the owning service.
 *  @param name resource type name.
 *  @param description human-readable description.
 */
final case class CreateResourceTypeRequest(
    namespace: String,
    name: String,
    description: String,
)
