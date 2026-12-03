-- Fleearn Production Cloudflare D1 Schema (SQLite)
-- Supports Android App and Web Version

CREATE TABLE IF NOT EXISTS users (
  uid TEXT PRIMARY KEY,
  serial_number INTEGER NOT NULL,
  role TEXT NOT NULL DEFAULT 'USER',
  name TEXT NOT NULL,
  father_name TEXT NOT NULL DEFAULT '',
  profile_photo_url TEXT,
  mobile TEXT NOT NULL,
  address TEXT NOT NULL DEFAULT '',
  email TEXT NOT NULL DEFAULT '',
  gender TEXT NOT NULL DEFAULT 'Other',
  age INTEGER NOT NULL DEFAULT 18,
  country TEXT NOT NULL DEFAULT 'Bangladesh',
  nid_or_birth_reg TEXT,
  organization_name TEXT,
  organization_email_or_web TEXT,
  organization_photo_url TEXT,
  referral_code_used TEXT,
  team_name TEXT,
  active_plan TEXT NOT NULL DEFAULT 'NONE',
  plan_days_remaining INTEGER NOT NULL DEFAULT 0,
  plan_purchased_at_ms INTEGER NOT NULL DEFAULT 0,
  plan_expires_at_ms INTEGER NOT NULL DEFAULT 0,
  plan_expired INTEGER NOT NULL DEFAULT 0,
  has_blue_verify_badge INTEGER NOT NULL DEFAULT 0,
  account_status TEXT NOT NULL DEFAULT 'ACTIVE',
  balance_bdt REAL NOT NULL DEFAULT 0.0,
  pending_balance_bdt REAL NOT NULL DEFAULT 0.0,
  total_withdrawn_bdt REAL NOT NULL DEFAULT 0.0,
  login_streak_days INTEGER NOT NULL DEFAULT 1,
  account_age_days INTEGER NOT NULL DEFAULT 1,
  monthly_withdrawals_used INTEGER NOT NULL DEFAULT 0,
  daily_activity_percent INTEGER NOT NULL DEFAULT 0,
  pin_salt TEXT NOT NULL,
  pin_hash TEXT NOT NULL,
  pin_enc TEXT,
  mfa_enabled INTEGER NOT NULL DEFAULT 0,
  totp_secret TEXT,
  totp_linked INTEGER NOT NULL DEFAULT 0,
  granted_permissions_json TEXT NOT NULL DEFAULT '[]',
  e2e_public_key TEXT,
  caller_tune_url TEXT,
  plan_activated_verified INTEGER NOT NULL DEFAULT 0,
  latitude REAL,
  longitude REAL,
  location_address TEXT,
  location_updated_at_iso TEXT,
  created_at_iso TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS sessions (
  token_id TEXT PRIMARY KEY,
  uid TEXT NOT NULL,
  revoked INTEGER NOT NULL DEFAULT 0,
  expires_at INTEGER NOT NULL,
  created_at INTEGER NOT NULL
);

CREATE TABLE IF NOT EXISTS user_location_history (
  id TEXT PRIMARY KEY,
  uid TEXT NOT NULL,
  latitude REAL NOT NULL,
  longitude REAL NOT NULL,
  location_address TEXT NOT NULL DEFAULT '',
  event_type TEXT NOT NULL DEFAULT 'LIVE',
  created_at_iso TEXT NOT NULL,
  created_at_ms INTEGER NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_user_location_history_uid_time ON user_location_history (uid, created_at_ms DESC);

CREATE TABLE IF NOT EXISTS transactions (
  id TEXT PRIMARY KEY,
  uid TEXT NOT NULL,
  type TEXT NOT NULL,
  title TEXT NOT NULL,
  amount_bdt REAL NOT NULL,
  is_credit INTEGER NOT NULL,
  fee_bdt REAL NOT NULL DEFAULT 0.0,
  status TEXT NOT NULL DEFAULT 'COMPLETED',
  created_at_iso TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS pending_deposits (
  transaction_ref TEXT PRIMARY KEY,
  uid TEXT NOT NULL,
  amount_bdt REAL NOT NULL,
  nagorik_txn_id TEXT,
  status TEXT NOT NULL DEFAULT 'PENDING',
  created_at_iso TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS withdrawals (
  id TEXT PRIMARY KEY,
  uid TEXT NOT NULL,
  method TEXT NOT NULL,
  wallet_number TEXT NOT NULL,
  bank_details_json TEXT,
  gross_amount_bdt REAL NOT NULL,
  charge_bdt REAL NOT NULL,
  net_payable_bdt REAL NOT NULL,
  status TEXT NOT NULL DEFAULT 'PENDING',
  created_at_iso TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS micro_jobs (
  id TEXT PRIMARY KEY,
  publisher_uid TEXT NOT NULL,
  title TEXT NOT NULL,
  description TEXT NOT NULL,
  category_id TEXT NOT NULL,
  category_name TEXT NOT NULL,
  thumbnails_json TEXT NOT NULL DEFAULT '[]',
  proof_fields_json TEXT NOT NULL DEFAULT '[]',
  price_per_slot_bdt REAL NOT NULL,
  total_slots INTEGER NOT NULL,
  remaining_slots INTEGER NOT NULL,
  region_type TEXT NOT NULL DEFAULT 'LOCAL',
  status TEXT NOT NULL DEFAULT 'PENDING',
  created_at_ms INTEGER NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS job_submissions (
  id TEXT PRIMARY KEY,
  job_id TEXT NOT NULL,
  worker_uid TEXT NOT NULL,
  proof_text TEXT NOT NULL,
  proof_media_url TEXT,
  proof_entries_json TEXT NOT NULL DEFAULT '[]',
  status TEXT NOT NULL DEFAULT 'PENDING',
  created_at_iso TEXT NOT NULL,
  created_at_ms INTEGER NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS ad_banners (
  id TEXT PRIMARY KEY,
  publisher_uid TEXT NOT NULL,
  media_url TEXT NOT NULL,
  is_video INTEGER NOT NULL DEFAULT 0,
  title TEXT NOT NULL,
  target_url TEXT,
  view_count INTEGER NOT NULL DEFAULT 0,
  duration_days INTEGER NOT NULL DEFAULT 30,
  duration_hours INTEGER NOT NULL DEFAULT 720,
  status TEXT NOT NULL DEFAULT 'PENDING',
  created_at_ms INTEGER NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS home_banners (
  id TEXT PRIMARY KEY,
  image_url TEXT NOT NULL,
  title TEXT NOT NULL,
  target_url TEXT
);

CREATE TABLE IF NOT EXISTS sponsors (
  id TEXT PRIMARY KEY,
  title TEXT NOT NULL,
  subtitle TEXT NOT NULL,
  banner_url TEXT NOT NULL,
  target_url TEXT NOT NULL,
  created_at_iso TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS resell_products (
  id TEXT PRIMARY KEY,
  product_code TEXT NOT NULL,
  publisher_uid TEXT NOT NULL,
  title TEXT NOT NULL,
  description TEXT NOT NULL,
  category TEXT NOT NULL,
  images_json TEXT NOT NULL DEFAULT '[]',
  variants_json TEXT NOT NULL DEFAULT '[]',
  admin_price_bdt REAL NOT NULL,
  resell_price_bdt REAL NOT NULL,
  stock_slots INTEGER NOT NULL,
  region_type TEXT NOT NULL DEFAULT 'LOCAL',
  status TEXT NOT NULL DEFAULT 'PENDING',
  created_at_ms INTEGER NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS resell_orders (
  id TEXT PRIMARY KEY,
  product_code TEXT NOT NULL,
  product_title TEXT NOT NULL,
  buyer_uid TEXT NOT NULL,
  publisher_uid TEXT NOT NULL DEFAULT '',
  customer_name TEXT NOT NULL,
  customer_mobile TEXT NOT NULL,
  customer_address TEXT NOT NULL,
  customer_email TEXT,
  customer_village TEXT NOT NULL DEFAULT '',
  customer_upazila TEXT NOT NULL DEFAULT '',
  customer_district TEXT NOT NULL DEFAULT '',
  customer_division TEXT NOT NULL DEFAULT '',
  customer_country TEXT NOT NULL DEFAULT '',
  customer_gender TEXT NOT NULL DEFAULT '',
  selected_variants_json TEXT NOT NULL DEFAULT '[]',
  paid_bdt REAL NOT NULL,
  admin_price_bdt REAL NOT NULL DEFAULT 0,
  cashback_credited_bdt REAL NOT NULL,
  held_released INTEGER NOT NULL DEFAULT 0,
  status TEXT NOT NULL DEFAULT 'PENDING',
  created_at_iso TEXT NOT NULL,
  created_at_ms INTEGER NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS notices (
  id TEXT PRIMARY KEY,
  title TEXT NOT NULL,
  body_text TEXT NOT NULL,
  attachment_url TEXT,
  attachment_type TEXT NOT NULL DEFAULT 'TEXT',
  created_at_iso TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS drive_offers (
  id TEXT PRIMARY KEY,
  operator_name TEXT NOT NULL,
  title TEXT NOT NULL,
  data_gb TEXT NOT NULL,
  voice_minutes TEXT NOT NULL,
  validity_days INTEGER NOT NULL,
  price_bdt REAL NOT NULL,
  commission_profit_bdt REAL NOT NULL
);

CREATE TABLE IF NOT EXISTS topup_packages (
  id TEXT PRIMARY KEY,
  game_name TEXT NOT NULL,
  diamonds_label TEXT NOT NULL,
  price_bdt REAL NOT NULL,
  cashback_bdt REAL NOT NULL
);

CREATE TABLE IF NOT EXISTS recharge_topups (
  id TEXT PRIMARY KEY,
  uid TEXT NOT NULL,
  request_type TEXT NOT NULL,
  operator_or_game TEXT NOT NULL,
  target_number_or_game_uid TEXT NOT NULL,
  amount_bdt REAL NOT NULL,
  cashback_bdt REAL NOT NULL,
  status TEXT NOT NULL DEFAULT 'PENDING'
);

CREATE TABLE IF NOT EXISTS smm_platforms (
  id TEXT PRIMARY KEY,
  name TEXT NOT NULL,
  instructions TEXT NOT NULL,
  reward_price_bdt REAL NOT NULL,
  tutorial_video_url TEXT,
  credential_fields_json TEXT NOT NULL DEFAULT '["Credential","Password"]',
  total_slots INTEGER NOT NULL DEFAULT 0,
  remaining_slots INTEGER NOT NULL DEFAULT 0,
  escrow_held INTEGER NOT NULL DEFAULT 0,
  creator_uid TEXT NOT NULL DEFAULT ''
);

CREATE TABLE IF NOT EXISTS smm_submissions (
  id TEXT PRIMARY KEY,
  platform_id TEXT NOT NULL,
  platform_name TEXT NOT NULL,
  creator_uid TEXT NOT NULL DEFAULT '',
  user_uid TEXT NOT NULL,
  user_name TEXT NOT NULL,
  entries_json TEXT NOT NULL DEFAULT '[]',
  reward_price_bdt REAL NOT NULL,
  moderator_code TEXT NOT NULL DEFAULT '',
  status TEXT NOT NULL DEFAULT 'PENDING',
  created_at_iso TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS support_tickets (
  id TEXT PRIMARY KEY,
  uid TEXT NOT NULL,
  type TEXT NOT NULL,
  title TEXT NOT NULL,
  description TEXT NOT NULL,
  telegram_username TEXT NOT NULL,
  status TEXT NOT NULL DEFAULT 'OPEN',
  reply TEXT
);

CREATE TABLE IF NOT EXISTS feedbacks (
  id TEXT PRIMARY KEY,
  uid TEXT NOT NULL,
  stars INTEGER NOT NULL,
  comment TEXT NOT NULL,
  created_at_iso TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS teams (
  id TEXT PRIMARY KEY,
  name TEXT UNIQUE NOT NULL,
  leader_uid TEXT NOT NULL,
  description TEXT NOT NULL DEFAULT '',
  team_link TEXT NOT NULL DEFAULT '',
  leader_telegram TEXT NOT NULL DEFAULT '',
  admin1_telegram TEXT NOT NULL DEFAULT '',
  admin2_telegram TEXT NOT NULL DEFAULT '',
  created_at_iso TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS e2e_relay (
  id TEXT PRIMARY KEY,
  sender_uid TEXT NOT NULL,
  sender_name TEXT NOT NULL,
  recipient_uid TEXT NOT NULL,
  message_type TEXT NOT NULL DEFAULT 'TEXT',
  ciphertext_base64 TEXT NOT NULL,
  sender_public_key_base64 TEXT NOT NULL,
  timestamp_millis INTEGER NOT NULL,
  delivered INTEGER NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS sfu_calls (
  call_id TEXT PRIMARY KEY,
  caller_uid TEXT NOT NULL,
  caller_name TEXT NOT NULL,
  callee_uid TEXT NOT NULL,
  callee_name TEXT NOT NULL,
  is_video INTEGER NOT NULL DEFAULT 0,
  caller_session_id TEXT NOT NULL,
  caller_track_name TEXT NOT NULL,
  callee_session_id TEXT,
  callee_track_name TEXT,
  status TEXT NOT NULL DEFAULT 'RINGING',
  updated_at INTEGER NOT NULL
);

CREATE TABLE IF NOT EXISTS quiz_claims (
  uid TEXT NOT NULL,
  date_key TEXT NOT NULL,
  reward_bdt REAL NOT NULL,
  last_attempt_ms INTEGER NOT NULL DEFAULT 0,
  PRIMARY KEY (uid, date_key)
);

CREATE TABLE IF NOT EXISTS target_claims (
  uid TEXT NOT NULL,
  target_type TEXT NOT NULL,
  claimed_at_iso TEXT NOT NULL,
  PRIMARY KEY (uid, target_type)
);

CREATE TABLE IF NOT EXISTS typing_submissions (
  id TEXT PRIMARY KEY,
  uid TEXT NOT NULL,
  article_text TEXT NOT NULL,
  status TEXT NOT NULL DEFAULT 'PENDING',
  created_at_iso TEXT NOT NULL,
  created_at_ms INTEGER NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS referral_verifications (
  referred_uid TEXT PRIMARY KEY,
  referrer_uid TEXT NOT NULL,
  verified_at_ms INTEGER NOT NULL,
  day_key TEXT NOT NULL,
  week_key TEXT NOT NULL,
  month_key TEXT NOT NULL,
  year_key TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS feed_posts (
  id TEXT PRIMARY KEY,
  author_uid TEXT NOT NULL,
  author_name TEXT NOT NULL DEFAULT '',
  title TEXT NOT NULL,
  body TEXT NOT NULL DEFAULT '',
  media_type TEXT NOT NULL DEFAULT 'TEXT',
  media_url TEXT,
  created_at_iso TEXT NOT NULL,
  created_at_ms INTEGER NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS user_notifications (
  id TEXT PRIMARY KEY,
  uid TEXT NOT NULL,
  title TEXT NOT NULL,
  body TEXT NOT NULL,
  kind TEXT NOT NULL DEFAULT 'GENERAL',
  ref_id TEXT,
  is_read INTEGER NOT NULL DEFAULT 0,
  created_at_iso TEXT NOT NULL,
  created_at_ms INTEGER NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS audio_tracks (
  id TEXT PRIMARY KEY,
  title TEXT NOT NULL,
  category TEXT NOT NULL DEFAULT 'BOTH',
  audio_url TEXT NOT NULL,
  uploaded_by TEXT NOT NULL DEFAULT '',
  created_at_iso TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS audit_logs (
  id TEXT PRIMARY KEY,
  actor_uid TEXT NOT NULL,
  actor_role TEXT NOT NULL,
  action TEXT NOT NULL,
  target_uid TEXT,
  reason TEXT NOT NULL,
  created_at_iso TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS promo_codes (
  id TEXT PRIMARY KEY,
  code TEXT UNIQUE NOT NULL,
  discount_bdt REAL NOT NULL DEFAULT 0.0,
  active INTEGER NOT NULL DEFAULT 1,
  created_at_iso TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS marketplace_categories (
  id TEXT PRIMARY KEY,
  target_type TEXT NOT NULL,
  name TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS smm_email_inventory (
  id TEXT PRIMARY KEY,
  platform_id TEXT NOT NULL,
  email_text TEXT NOT NULL,
  claimed_by_uid TEXT,
  claimed_at_iso TEXT
);

CREATE TABLE IF NOT EXISTS publisher_chats (
  id TEXT PRIMARY KEY,
  context_id TEXT NOT NULL DEFAULT '',
  buyer_uid TEXT NOT NULL,
  publisher_uid TEXT NOT NULL,
  sender_uid TEXT NOT NULL,
  sender_name TEXT NOT NULL DEFAULT '',
  message_type TEXT NOT NULL DEFAULT 'TEXT',
  content TEXT NOT NULL,
  voice_duration_sec INTEGER NOT NULL DEFAULT 0,
  created_at_iso TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS discover_groups (
  id TEXT PRIMARY KEY,
  code5 TEXT UNIQUE NOT NULL,
  name TEXT NOT NULL,
  description TEXT NOT NULL DEFAULT '',
  avatar_url TEXT,
  allowed_plans_json TEXT NOT NULL DEFAULT '["PREMIUM"]',
  allow_member_messages INTEGER NOT NULL DEFAULT 1,
  creator_uid TEXT NOT NULL DEFAULT '',
  active_call_room_id TEXT,
  active_call_is_video INTEGER NOT NULL DEFAULT 0,
  created_at_iso TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS discover_group_members (
  group_id TEXT NOT NULL,
  uid TEXT NOT NULL,
  name TEXT NOT NULL DEFAULT '',
  joined_at_iso TEXT NOT NULL,
  PRIMARY KEY (group_id, uid)
);

CREATE TABLE IF NOT EXISTS discover_group_messages (
  id TEXT PRIMARY KEY,
  group_id TEXT NOT NULL,
  sender_uid TEXT NOT NULL,
  sender_name TEXT NOT NULL DEFAULT '',
  sender_plan TEXT NOT NULL DEFAULT 'NONE',
  message_type TEXT NOT NULL DEFAULT 'TEXT',
  content TEXT NOT NULL,
  voice_duration_sec INTEGER NOT NULL DEFAULT 0,
  created_at_iso TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS discover_group_call_participants (
  group_id TEXT NOT NULL,
  uid TEXT NOT NULL,
  name TEXT NOT NULL DEFAULT '',
  session_id TEXT NOT NULL DEFAULT 'webrtc',
  track_name TEXT NOT NULL DEFAULT '',
  is_video INTEGER NOT NULL DEFAULT 0,
  updated_at INTEGER NOT NULL,
  PRIMARY KEY (group_id, uid)
);

CREATE TABLE IF NOT EXISTS discover_group_rtc_signals (
  id TEXT PRIMARY KEY,
  group_id TEXT NOT NULL,
  from_uid TEXT NOT NULL,
  to_uid TEXT NOT NULL,
  signal_type TEXT NOT NULL,
  payload_json TEXT NOT NULL,
  created_at INTEGER NOT NULL
);

CREATE TABLE IF NOT EXISTS rtc_p2p_calls (
  call_id TEXT PRIMARY KEY,
  caller_uid TEXT NOT NULL,
  caller_name TEXT NOT NULL DEFAULT '',
  callee_uid TEXT NOT NULL,
  callee_name TEXT NOT NULL DEFAULT '',
  is_video INTEGER NOT NULL DEFAULT 0,
  sdp_offer TEXT,
  sdp_answer TEXT,
  caller_ice_json TEXT NOT NULL DEFAULT '[]',
  callee_ice_json TEXT NOT NULL DEFAULT '[]',
  status TEXT NOT NULL DEFAULT 'RINGING',
  updated_at INTEGER NOT NULL
);

CREATE TABLE IF NOT EXISTS app_settings (
  key TEXT PRIMARY KEY,
  value_json TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS website_cms (
  id TEXT PRIMARY KEY,
  cms_json TEXT NOT NULL DEFAULT '{}',
  apk_releases_json TEXT NOT NULL DEFAULT '[]',
  honorable_persons_json TEXT NOT NULL DEFAULT '[]',
  gallery_posts_json TEXT NOT NULL DEFAULT '[]',
  updated_at_iso TEXT NOT NULL DEFAULT ''
);

INSERT OR IGNORE INTO website_cms (id, cms_json, apk_releases_json, honorable_persons_json, gallery_posts_json, updated_at_iso) VALUES
  ('main', '{}', '[]', '[]', '[]', '2026-11-30 00:00');

-- Initial Seed Data
INSERT OR IGNORE INTO app_settings (key, value_json) VALUES
  ('company_config', '{"companyName":"Fleearn Bangladesh Ltd.","email":"hello.fleearn@yahoo.com","address":"Chittagong, Bangladesh","website":"www.fleearn.site"}'),
  ('rates_config', '{"sendMoneyFeeBdt":10.0,"jobPostFeeRate":0.10,"teamCreateFeeBdt":1500.0,"productPostFeeBdt":25.0,"typingJobRewardBdt":0.50,"typingJobTitle":"","adViewRewardBdt":0.10,"referralGen1Bdt":100.0,"referralGen2Bdt":30.0,"referralGen3Bdt":20.0,"courseEnabled":true,"p2pEnabled":true,"maintenanceMode":false,"maintenanceTitle":"","adViewLinks":[]}'),
  ('company_profit', '{"totalCompanyProfitBdt":0.0,"withdrawChargesBdt":0.0,"sendMoneyFeesBdt":0.0,"jobPostFeesBdt":0.0,"teamCreationFeesBdt":0.0,"productPostFeesBdt":0.0,"adRevenueBdt":0.0,"expiredTargetProfitBdt":0.0}'),
  ('withdraw_banks', '{"bkashEnabled":true,"nagadEnabled":true,"redotpayEnabled":true,"swiftEnabled":true}'),
  ('app_update_popup', '{"title":"","linkUrl":"","latestVersionCode":0}');

INSERT OR IGNORE INTO home_banners (id, image_url, title, target_url) VALUES
  ('banner_seed_1', 'https://pub-5ee018763464453c8831c7e7512cc8f6.r2.dev/hero.jpg', 'Welcome to Fleearn Bangladesh Ltd.', 'https://www.fleearn.site');

INSERT OR IGNORE INTO sponsors (id, title, subtitle, banner_url, target_url, created_at_iso) VALUES
  ('spon_1', 'Fleearn Official Sponsor', 'Earn daily and grow your team with secure Nagorik Pay deposits.', 'https://pub-5ee018763464453c8831c7e7512cc8f6.r2.dev/hero.jpg', 'https://www.fleearn.site', '2026-11-26');

INSERT OR IGNORE INTO notices (id, title, body_text, attachment_url, attachment_type, created_at_iso) VALUES
  ('notice_seed_1', 'Chittagong Operations Live', 'Fleearn Bangladesh Ltd. headquarters in Chittagong, Bangladesh is active. Support: hello.fleearn@yahoo.com', 'https://www.fleearn.site', 'TEXT', '2026-11-26');

INSERT OR IGNORE INTO drive_offers (id, operator_name, title, data_gb, voice_minutes, validity_days, price_bdt, commission_profit_bdt) VALUES
  ('drv_1', 'Grameenphone', 'GP 20GB + 300 Min', '20 GB', '300 Min', 30, 499.0, 25.0),
  ('drv_2', 'Robi', 'Robi 15GB Super Pack', '15 GB', '200 Min', 30, 399.0, 20.0);

INSERT OR IGNORE INTO topup_packages (id, game_name, diamonds_label, price_bdt, cashback_bdt) VALUES
  ('top_1', 'Free Fire', '115 Diamonds', 95.0, 5.0),
  ('top_2', 'PUBG Mobile', '60 UC', 120.0, 6.0);

INSERT OR IGNORE INTO smm_platforms (id, name, instructions, reward_price_bdt, tutorial_video_url, credential_fields_json, creator_uid) VALUES
  ('smm_1', 'Instagram Account Task', 'Follow the official instructions and submit requested account boxes below.', 15.0, NULL, '["Username / UID","Password / PIN"]', '2506602591'),
  ('smm_2', 'Facebook Page Task', 'Create or verify task details as instructed and submit credentials.', 20.0, NULL, '["Profile Link / UID","Verification Code"]', '2506602591');

INSERT OR IGNORE INTO marketplace_categories (id, target_type, name) VALUES
  ('social', 'JOB', 'Social Tasks'),
  ('app', 'JOB', 'App Testing'),
  ('review', 'JOB', 'Reviews'),
  ('signup', 'JOB', 'Signups'),
  ('prod_elec', 'PRODUCT', 'Electronics'),
  ('prod_fash', 'PRODUCT', 'Fashion'),
  ('prod_gadg', 'PRODUCT', 'Gadgets'),
  ('prod_life', 'PRODUCT', 'Lifestyle');
