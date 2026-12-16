package org.aulune.rajtigo
package application
package grant


/** Reference to a concrete resource instance a role grant is scoped to.
 *  @param resourceType type of the referenced resource, formatted
 *    `{namespace}.{name}`.
 *  @param resourceId ID of the referenced resource. Accepts 1–63 digits or a
 *    1–63 character lowercase ASCII ID starting with a letter and ending with a
 *    letter or digit, with hyphens allowed inside. IDs containing only
 *    lowercase ASCII letters and underscores are also accepted.
 */
final case class ResourceReference(
    resourceType: String,
    resourceId: String,
)
