package org.aulune.rajtigo
package adapters

import org.aulune.rajtigo.domain.UserId


/** Verifies access tokens minted by autentigo, without the ability to mint new
 *  ones.
 *  @tparam F effect type.
 */
trait AccessTokenVerifier[F[_]]:
  /** Returns the ID of the user whom this token identifies, or `None` if the
   *  token is missing, malformed, unsigned by the expected key, or expired.
   *  @param token token as string.
   */
  def decode(token: String): F[Option[UserId]]
