package org.aulune.rajtigo
package domain
package grant


/** Repository for [[Grant]]s of roles to users.
 *  @tparam F effect type.
 */
trait GrantRepository[F[_]]:
  /** Persists a grant.
   *  @param elem grant to persist, valid against the role's applicable resource
   *    types.
   *  @return grant if success, otherwise the violated [[GrantConstraint]].
   *  @note This method is idempotent.
   */
  def persist(elem: Grant): F[Either[GrantConstraint, Grant]]

  /** Returns a grant, if the user holds it.
   *  @param id identity of the grant to look up.
   *  @return the grant, if `id`'s user holds `id`'s role scoped to `id`'s
   *    resource, else `None`.
   */
  def get(id: GrantId): F[Option[Grant]]

  /** Revokes a role from a user.
   *  @param id identity of the grant to revoke.
   *  @return `false` if the role isn't registered, `true` otherwise.
   *  @note This method is idempotent.
   */
  def revoke(id: GrantId): F[Boolean]
