package org.aulune.rajtigo
package adapters


import cats.effect.Sync
import cats.effect.kernel.Clock
import cats.syntax.all.given
import com.nimbusds.jose.jwk.JWK
import io.circe.Decoder
import io.circe.parser.decode as decodeJson
import org.aulune.rajtigo.domain.UserId
import pdi.jwt.JwtAlgorithm
import pdi.jwt.JwtCirce
import pdi.jwt.JwtOptions

import java.security.interfaces.ECPublicKey
import java.util.UUID


/** [[AccessTokenVerifier]] implementation that checks tokens against an
 *  autentigo-issued ES256 signature.
 *  @param issuer expected `iss` claim.
 *  @param publicKey EC public key autentigo signs access tokens with.
 *  @tparam F effect type.
 */
final class JwtAccessTokenVerifier[F[_]: Sync: Clock](
    issuer: String,
    audience: String,
    publicKey: ECPublicKey,
) extends AccessTokenVerifier[F]:

  // Expiration is checked manually below.
  private val options = JwtOptions(expiration = false)
  private val algo = JwtAlgorithm.ES256

  override def decode(token: String): F[Option[UserId]] =
    for
      now <- Clock[F].realTimeInstant
      payloadO = JwtCirce
        .decodeAll(token, publicKey, Seq(algo), options)
        .toOption
        .collect {
          case (header, claim, _) if header.typ.contains("at+jwt") &&
               claim.audience.exists(_.contains(audience)) => claim
        }
        .flatMap(claim => decodeJson[AccessTokenPayload](claim.toJson).toOption)
    yield payloadO
      .filter(p => p.iss == issuer && p.iat <= now.getEpochSecond && p.exp > now.getEpochSecond)
      .map(p => UserId(p.sub))

  private case class AccessTokenPayload(
      iss: String,
      sub: String,
      exp: Long,
      iat: Long,
  )

  private given Decoder[AccessTokenPayload] = Decoder.derived


object JwtAccessTokenVerifier:
  /** Builds an instance from a PEM-encoded EC public key.
   *  @param issuer expected `iss` claim.
   *  @param publicKeyPem PEM-encoded EC public key.
   *  @tparam F effect type.
   *  @throws IllegalArgumentException if the PEM can't be parsed as an EC
   *    public key.
   */
  def build[F[_]: Sync: Clock](
      issuer: String,
      audience: String,
      publicKeyPem: PemKey,
  ): F[JwtAccessTokenVerifier[F]] = Sync[F].delay {
    val key = JWK.parseFromPEMEncodedObjects(publicKeyPem).toECKey
    new JwtAccessTokenVerifier[F](issuer, audience, key.toECPublicKey)
  }
