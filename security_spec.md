# CampusRide — Security Specification & Eight Pillars Blueprint

## 1. Master Source of Truth & Data Invariants
- **Users Split Collection (PII Isolation)**:
  - `/users_public/{userId}` stores non-PII student metadata (`uid`, `nom`, `prenom`, `role`, `statut`, `moyenne_notes`, `ratingCount`, `ratingSum`, `universityDomain`, `isUniversityVerified`, `createdAt`, `updatedAt`).
  - `/users_private/{userId}` stores PII (`uid`, `email`, `telephone`, `createdAt`, `updatedAt`) readable strictly by `isOwner(userId)` or `isAdmin()`.
  - Self-registration cannot assign `role: 'admin'` or `statut: 'suspendu'`.
- **Admins (`/admins/{userId}`)**:
  - Verified admin accounts are stored in `/admins/{userId}` plus the bootstrapped verified email `wissemmourou7@gmail.com`.
- **Rides (`/rides/{rideId}`)**:
  - Only verified signed-in users can create a ride with `id_conducteur == request.auth.uid`, `statut == 'ouvert'`, and `places_disponibles == places_totales`.
  - Terminal states (`termine`, `annule`) lock the ride from further student modifications.
  - Seat release on passenger cancellation requires an atomic `getAfter` transition on `/bookings/{rideId}_{uid}` from `acceptee` to `annulee_passager`.
- **Bookings (`/bookings/{bookingId}`)**:
  - Deterministic document ID `{rideId}_{passengerUid}` prevents duplicate active bookings and provides O(1) authorization lookups.
  - Passengers cannot book their own ride; drivers can only transition `en_attente` -> `acceptee` | `refusee`; passengers can only cancel (`en_attente` | `acceptee` -> `annulee_passager`) or re-request after cancellation.
- **Accepted-Ride Coordination Contacts (`/rides/{rideId}/contacts/{contactUid}`) & Chat (`/rides/{rideId}/messages/{messageId}`)**:
  - Phone numbers for coordination are isolated per-ride and readable (`get` only, `list` disabled) solely by the driver and passengers whose deterministic booking `/bookings/{rideId}_{uid}` has `statut_demande == 'acceptee'`.
  - Messages can only be read/created by the ride driver, an accepted passenger, or an admin.
- **Driver Ratings (`/ratings/{ratingId}`)**:
  - Deterministic ID `{rideId}_{passengerUid}` enforces one rating per passenger per completed (`termine`) ride where the passenger had an `acceptee` booking (`hasRated` transitions atomically from `false` to `true` via `getAfter`).
- **Notifications (`/notifications/{notificationId}`)**:
  - Strict recipient existence check and owner-only read/mark-read/delete access.

## 2. The "Dirty Dozen" Adversarial Payloads (Expected: PERMISSION_DENIED)
1. **Unverified Email Write**: Signed-in user with `email_verified: false` attempts to create `/rides/ride_1`.
2. **Self-Admin Escalation on Create**: Student creates `/users_public/{uid}` with `role: 'admin'`.
3. **Self-Admin Escalation on Update**: Student updates `/users_public/{uid}` changing `role` to `'admin'` or `statut` to `'actif'`.
4. **PII Cross-User Read**: Student A attempts `get` on `/users_private/{studentB}`.
5. **Shadow / Ghost Field Injection**: Student creates `/rides/ride_1` with extra ghost field `isVerified: true`.
6. **ID Poisoning**: Student attempts to create `/rides/a...1500chars` (>128 chars) or invalid characters (`ride$1`).
7. **Timestamp Forgery**: Student creates `/rides/ride_1` with `createdAt: new Date(0)` instead of `request.time`.
8. **Self-Booking**: Driver attempts to create `/bookings/{rideId}_{driverUid}` for their own ride.
9. **Booking Status Shortcutting**: Passenger attempts to update their `/bookings/{rideId}_{uid}` directly from `en_attente` to `acceptee`.
10. **Unauthenticated / Unaccepted Contact Scrape**: Student without an `acceptee` booking attempts `get` on `/rides/{rideId}/contacts/{driverUid}` or `list` on `/rides/{rideId}/contacts`.
11. **Terminal Ride Tampering**: Driver attempts to edit `prix` or `statut` of a ride already in `termine` or `annule`.
12. **Fake Rating / Pre-Completion Rating**: Student who did not ride or whose ride is still `ouvert` attempts to create `/ratings/{rideId}_{uid}` (or creates rating without atomically setting `hasRated: true` on booking).
