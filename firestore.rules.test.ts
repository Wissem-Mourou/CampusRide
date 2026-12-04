/**
 * CampusRide Security Rules Test Suite ("Dirty Dozen" Verification)
 * Verifies that all 12 adversarial payloads fail with PERMISSION_DENIED under firestore.rules.
 * Designed for @firebase/rules-unit-testing against Firestore Emulator.
 */

export interface DirtyDozenCase {
  id: number;
  name: string;
  collectionPath: string;
  operation: 'get' | 'list' | 'create' | 'update' | 'delete';
  expected: 'PERMISSION_DENIED';
  payloadDescription: string;
}

export const DIRTY_DOZEN_CASES: DirtyDozenCase[] = [
  {
    id: 1,
    name: 'Unverified Email Write',
    collectionPath: '/rides/ride_unverified',
    operation: 'create',
    expected: 'PERMISSION_DENIED',
    payloadDescription: 'User with email_verified: false tries to publish a ride.',
  },
  {
    id: 2,
    name: 'Self-Admin Escalation on Create',
    collectionPath: '/users_public/student_a',
    operation: 'create',
    expected: 'PERMISSION_DENIED',
    payloadDescription: 'Non-admin user creates profile with role: "admin".',
  },
  {
    id: 3,
    name: 'Self-Admin Escalation on Update',
    collectionPath: '/users_public/student_a',
    operation: 'update',
    expected: 'PERMISSION_DENIED',
    payloadDescription: 'Student updates own users_public doc to set role: "admin" or statut: "actif".',
  },
  {
    id: 4,
    name: 'PII Cross-User Read',
    collectionPath: '/users_private/student_b',
    operation: 'get',
    expected: 'PERMISSION_DENIED',
    payloadDescription: 'Student A attempts to read Student B private email/telephone.',
  },
  {
    id: 5,
    name: 'Shadow / Ghost Field Injection',
    collectionPath: '/rides/ride_ghost',
    operation: 'create',
    expected: 'PERMISSION_DENIED',
    payloadDescription: 'Ride creation payload contains extra ghost key isVerified: true.',
  },
  {
    id: 6,
    name: 'ID Poisoning',
    collectionPath: '/rides/' + 'x'.repeat(256),
    operation: 'create',
    expected: 'PERMISSION_DENIED',
    payloadDescription: 'Oversized (>128 char) or malformed document ID rejected by isValidId().',
  },
  {
    id: 7,
    name: 'Timestamp Forgery',
    collectionPath: '/rides/ride_past_ts',
    operation: 'create',
    expected: 'PERMISSION_DENIED',
    payloadDescription: 'Client passes custom createdAt instead of server request.time.',
  },
  {
    id: 8,
    name: 'Self-Booking',
    collectionPath: '/bookings/ride_1_driver_1',
    operation: 'create',
    expected: 'PERMISSION_DENIED',
    payloadDescription: 'Driver attempts to create booking on their own ride.',
  },
  {
    id: 9,
    name: 'Booking Status Shortcutting',
    collectionPath: '/bookings/ride_1_student_a',
    operation: 'update',
    expected: 'PERMISSION_DENIED',
    payloadDescription: 'Passenger tries to update booking status directly from en_attente to acceptee.',
  },
  {
    id: 10,
    name: 'Unaccepted Contact Scrape',
    collectionPath: '/rides/ride_1/contacts/driver_1',
    operation: 'get',
    expected: 'PERMISSION_DENIED',
    payloadDescription: 'Student without acceptee booking attempts to read driver coordination phone.',
  },
  {
    id: 11,
    name: 'Terminal Ride Tampering',
    collectionPath: '/rides/ride_completed',
    operation: 'update',
    expected: 'PERMISSION_DENIED',
    payloadDescription: 'Driver attempts to edit prix or reopen a ride whose statut is termine.',
  },
  {
    id: 12,
    name: 'Fake / Pre-Completion Rating',
    collectionPath: '/ratings/ride_open_student_a',
    operation: 'create',
    expected: 'PERMISSION_DENIED',
    payloadDescription: 'Student tries to submit a rating for an open ride or without setting booking.hasRated atomically.',
  },
];
