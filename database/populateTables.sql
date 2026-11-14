
-- ==========================================
-- Populate user_info
-- ==========================================

INSERT INTO user_info
    (username, email, password_hash, role)
VALUES
    ('admin', 'admin@example.com', 'TEST_HASH_ADMIN', 'admin'),
    ('titan', 'titan@example.com', 'TEST_HASH_TITAN', 'user'),
    ('testuser', 'testuser@example.com', 'TEST_HASH_USER', 'user');


-- ==========================================
-- Populate torrents
-- ==========================================

INSERT INTO torrents
    (title, description, category, file_size_bytes,
     info_hash, magnet_uri, source_url, verification_status)
VALUES

(
    'Ubuntu Linux 64-bit',
    'Ubuntu Linux desktop operating system installer.',
    'Operating System',
    5153960755,
    '1111111111111111111111111111111111111111',
    'magnet:?xt=urn:btih:1111111111111111111111111111111111111111',
    'https://ubuntu.com/download',
    'verified'
),

(
    'Debian Linux 64-bit',
    'Debian Linux operating system installation image.',
    'Operating System',
    4000000000,
    '2222222222222222222222222222222222222222',
    'magnet:?xt=urn:btih:2222222222222222222222222222222222222222',
    'https://www.debian.org/distrib/',
    'verified'
),

(
    'Linux Mint Cinnamon',
    'Linux Mint Cinnamon desktop edition.',
    'Operating System',
    3000000000,
    '3333333333333333333333333333333333333333',
    'magnet:?xt=urn:btih:3333333333333333333333333333333333333333',
    'https://linuxmint.com/',
    'unverified'
),

(
    'Example Open Source Software',
    'Example software distribution listing for testing.',
    'Software',
    104857600,
    '4444444444444444444444444444444444444444',
    'magnet:?xt=urn:btih:4444444444444444444444444444444444444444',
    'https://example.com/software',
    'unverified'
),

(
    'Blender 3D Software',
    'Open-source 3D creation and modeling software.',
    'Software',
    250000000,
    '5555555555555555555555555555555555555555',
    'magnet:?xt=urn:btih:5555555555555555555555555555555555555555',
    'https://www.blender.org/',
    'verified'
),

(
    'Big Buck Bunny',
    'Open animated short film produced by the Blender Foundation.',
    'Media',
    500000000,
    '6666666666666666666666666666666666666666',
    'magnet:?xt=urn:btih:6666666666666666666666666666666666666666',
    'https://peach.blender.org/',
    'verified'
),

(
    'Wikipedia Offline Archive',
    'Offline encyclopedia archive for local browsing.',
    'Data',
    1500000000,
    '7777777777777777777777777777777777777777',
    'magnet:?xt=urn:btih:7777777777777777777777777777777777777777',
    'https://www.kiwix.org/',
    'unverified'
),

(
    'Open Data Sample Collection',
    'Sample collection of openly available datasets.',
    'Data',
    750000000,
    '8888888888888888888888888888888888888888',
    'magnet:?xt=urn:btih:8888888888888888888888888888888888888888',
    'https://data.gov/',
    'unverified'
);


-- ==========================================
-- Verify inserted records
-- ==========================================

SELECT * FROM user_info;

SELECT * FROM torrents;
