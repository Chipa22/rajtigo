package org.aulune.rajtigo
package domain
package resource

/** Identifier of a concrete resource instance. */
opaque type ResourceId <: String = String


object ResourceId:
  private val regex =
    "(?:[a-z](?:[a-z0-9-]{0,61}[a-z0-9])?|[0-9]{1,63}|[a-z_]+)".r

  /** Accepts AIP-122-style IDs of up to 63 characters, either all digits or
   *  starting with a lowercase ASCII letter and using letters, digits, and
   *  interior hyphens. Existing IDs of lowercase letters and underscores are
   *  also accepted.
   *  @param id resource id.
   */
  def apply(id: String): Option[ResourceId] = Option.when(regex.matches(id))(id)

  /** Unsafe constructor to use inside always-valid boundary.
   *  @param id resource id.
   *  @throws IllegalArgumentException if given params are invalid.
   */
  def unsafe(id: String): ResourceId =
    apply(id).getOrElse(throw IllegalArgumentException())
