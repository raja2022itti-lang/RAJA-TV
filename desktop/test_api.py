import unittest
from unittest.mock import patch
import api

class ApiTests(unittest.TestCase):
    def test_login_and_verify(self):
        with patch.object(api, 'post', return_value=(200, {'ok': True, 'server': 'https://example.com/', 'username': 'u', 'password': 'p'})), patch.object(api, 'subscription', return_value={'user_info': {'auth': 1, 'status': 'Active'}}):
            a = api.login(' u ', ' p ')
            self.assertEqual(a.server, 'https://example.com')
            self.assertEqual(a.username, 'u')
    def test_unknown_user_found_server(self):
        replies = [(404, {'error': 'unknown', 'servers': ['https://example.com']}), (200, {'ok': True, 'server': 'https://example.com', 'username': 'u', 'password': 'p'})]
        with patch.object(api, 'post', side_effect=replies) as post, patch.object(api, 'subscription', return_value={'user_info': {'auth': 1, 'status': 'Active'}}):
            self.assertEqual(api.login('u', 'p').server, 'https://example.com')
            self.assertEqual(post.call_args.kwargs['server'], 'https://example.com')
    def test_denial(self):
        with patch.object(api, 'post', return_value=(403, {'ok': False, 'error': 'expired'})):
            with self.assertRaisesRegex(api.ServiceError, 'انتهى'):
                api.login('u', 'p')
    def test_url_encodes_credentials(self):
        a = api.Account('https://example.com', 'a/b', 'x y')
        self.assertEqual(api.stream_url(a, 'live', '123'), 'https://example.com/live/a%2Fb/x%20y/123.ts')
        with self.assertRaises(api.ServiceError): api.stream_url(a, 'movie', '../x')
    def test_no_credentials_in_repr(self):
        self.assertNotIn('secret', repr(api.Account('https://example.com','u','secret')))
    def test_episodes_flatten(self):
        with patch.object(api, 'subscription', return_value={'episodes': {'1': [{'id': '10'}], '2': [{'id': '20'}]}}):
            self.assertEqual([e['season_label'] for e in api.get_episodes(None, '1')], ['1', '2'])

    def test_connection_problem_names_the_panel_without_exposing_url(self):
        from urllib.error import URLError
        import socket
        with patch.object(api, 'urlopen', side_effect=URLError(socket.gaierror('internal secret url'))):
            with self.assertRaises(api.ServiceError) as result:
                api.post('/api/login', 'user', 'secret')
            self.assertEqual(result.exception.code, 'dns')
            self.assertIn('لوحة راجا', str(result.exception))
            self.assertNotIn('secret', str(result.exception))
    def test_provider_timeout_is_not_reported_as_bad_password(self):
        import socket
        from urllib.error import URLError
        with patch.object(api, 'post', return_value=(404, {'error': 'unknown', 'servers': ['https://example.com']})), patch.object(api, 'urlopen', side_effect=URLError(socket.timeout())):
            with self.assertRaises(api.ServiceError) as result:
                api.login('user', 'password')
            self.assertEqual(result.exception.code, 'timeout')
            self.assertIn('سيرفر الاشتراك', str(result.exception))
    def test_invalid_json_is_not_reported_as_internet_outage(self):
        from unittest.mock import MagicMock
        response = MagicMock(); response.status = 200; response.read.return_value = b'not-json'
        response.__enter__.return_value = response
        with patch.object(api, 'urlopen', return_value=response):
            with self.assertRaises(api.ServiceError) as result:
                api.request_json('https://example.com', service='لوحة راجا')
            self.assertEqual(result.exception.code, 'response')

    def test_provider_uses_the_same_player_identity_as_android(self):
        from unittest.mock import MagicMock
        response = MagicMock(); response.status = 200; response.read.return_value = b'{}'
        response.__enter__.return_value = response
        with patch.object(api, 'urlopen', return_value=response) as open_mock:
            api.subscription(api.Account('https://example.com', 'u', 'p'))
        self.assertEqual(open_mock.call_args.args[0].get_header('User-agent'), 'RAJA TV/1.0 (Linux; Android)')

    def test_https_trust_store_works_if_system_store_is_empty(self):
        import ssl
        empty_context = ssl.SSLContext(ssl.PROTOCOL_TLS_CLIENT)
        before = empty_context.cert_store_stats()['x509_ca']
        with patch.object(api.ssl, 'create_default_context', return_value=empty_context):
            ctx = api.secure_context()
        self.assertGreater(ctx.cert_store_stats()['x509_ca'], before)
        self.assertTrue(ctx.check_hostname)
        self.assertEqual(ctx.verify_mode, ssl.CERT_REQUIRED)

    def test_https_request_uses_verified_context(self):
        import ssl
        from unittest.mock import MagicMock
        response = MagicMock(); response.status = 200; response.read.return_value = b'{}'
        response.__enter__.return_value = response
        with patch.object(api, 'urlopen', return_value=response) as request:
            api.request_json('https://example.com')
        ctx = request.call_args.kwargs['context']
        self.assertTrue(ctx.check_hostname)
        self.assertEqual(ctx.verify_mode, ssl.CERT_REQUIRED)



class ParityTests(unittest.TestCase):
    def test_guide_keys_match_tv(self):
        for name in ('BEIN SPORTS 01 4K', 'beIN_SPORTS1_DIGITAL_Mono_AR.bein', 'AR: beIN Sports 1 HD'):
            self.assertEqual(api.guide_key(name), 'beinsports1')
        self.assertEqual(api.guide_candidates('MBC 1 KSA'), ['mbc1ksa', 'mbc1'])
        self.assertEqual(api.guide_candidates('MBC Bollywood'), ['mbcbollywood'])

    def test_now_and_next(self):
        t = 1_763_500_000_000
        guide = {'keys': {'mbc1': 0}, 'p': [[[t, t + 1000, 'A'], [t + 1000, t + 2000, 'B'], [t + 2000, t + 3000, 'C']]]}
        progs = api.programmes_for(guide, {'name': 'MBC 1 HD'}, t + 500)
        current, upcoming = api.now_and_next(progs, t + 500)
        self.assertEqual((current[2], upcoming[2]), ('A', 'B'))

    def test_schedule_blocks_israel_and_keeps_today(self):
        now = 1_763_500_000_000
        day = (now + api.RIYADH_MS) // 86_400_000 * 86_400_000 - api.RIYADH_MS
        data = {'comps': [{'id': 'ksa.1', 'name': 'دوري'}], 'm': [
            {'id': '1', 'c': 'ksa.1', 'ko': day + 3600_000, 'h': {'n': 'الهلال'}, 'a': {'n': 'النصر'}},
            {'id': '2', 'c': 'isr.1', 'ko': day + 3600_000, 'h': {'n': 'A'}, 'a': {'n': 'B'}},
            {'id': '3', 'c': 'uefa.cl', 'ko': day + 3600_000, 'h': {'n': 'Maccabi Haifa'}, 'a': {'n': 'X'}},
            {'id': '4', 'c': 'uefa.cl', 'ko': day + 3600_000, 'h': {'n': 'X'}, 'a': {'n': 'Y'}, 'v': 'Tel Aviv'},
            {'id': '5', 'c': 'ksa.1', 'ko': day - 3600_000, 'h': {'n': 'C'}, 'a': {'n': 'D'}},
            {'id': '6', 'c': 'club.friendly', 'ko': day + 3600_000, 'h': {'n': 'E'}, 'a': {'n': 'F'}}]}
        self.assertEqual([m['id'] for m in api.parse_schedule(data, now)], ['1'])

    def test_trailer_links(self):
        self.assertEqual(api.trailer_url('dQw4w9WgXcQ'), 'https://www.youtube.com/watch?v=dQw4w9WgXcQ')
        self.assertEqual(api.trailer_url('javascript:alert(1)'), '')

    def test_account_info(self):
        with patch.object(api, 'subscription', return_value={'user_info': {'status': 'Active', 'exp_date': '1800000000', 'max_connections': '2', 'active_cons': '1'}}):
            self.assertEqual(api.account_info(None), {'status': 'Active', 'expires': 1800000000, 'max_connections': 2, 'active_connections': 1})


class StoreTests(unittest.TestCase):
    def setUp(self):
        import tempfile, store
        self.store_module = store
        self.s = store.Store(tempfile.mkdtemp()); self.s.user = 'u1'

    def test_favorites_per_user(self):
        self.assertTrue(self.s.toggle_favorite('live', 5)); self.assertTrue(self.s.is_favorite('live', '5'))
        self.s.user = 'u2'; self.assertFalse(self.s.is_favorite('live', 5))
        self.s.user = 'u1'; self.assertFalse(self.s.toggle_favorite('live', 5)); self.assertEqual(self.s.favorites('live'), [])

    def test_progress_rules(self):
        self.s.set_progress('movie:1', 30_000, 6_000_000, {'kind': 'movie'}); self.assertIsNone(self.s.progress('movie:1'))
        self.s.set_progress('movie:1', 600_000, 6_000_000, {'kind': 'movie'}); self.assertEqual(self.s.progress('movie:1')['pos'], 600_000)
        reread = self.store_module.Store(self.s.dir); reread.user = 'u1'; self.assertEqual(reread.recent_progress()[0]['key'], 'movie:1')
        self.s.set_progress('movie:1', 5_950_000, 6_000_000, {'kind': 'movie'}); self.assertIsNone(self.s.progress('movie:1'))

    def test_password_only_saved_with_dpapi(self):
        saved = self.s.remember('u1', 'Pw-7319')
        self.assertEqual(saved, self.store_module.can_save_passwords())
        if saved:
            self.assertEqual(self.s.password_of('u1'), 'Pw-7319')
            self.assertNotIn('Pw-7319', self.s.file.read_text(encoding='utf-8'))
        else:
            self.assertEqual(self.s.accounts(), [])

    def test_catalog_cache(self):
        self.s.write_catalog('https://x', {'live': [[], [{'stream_id': 1}]]})
        self.assertEqual(self.s.read_catalog('https://x')['live'][1][0]['stream_id'], 1)
        self.s.user = 'other'; self.assertIsNone(self.s.read_catalog('https://x'))



class UpdaterTests(unittest.TestCase):
    def test_versions(self):
        import updater
        self.assertTrue(updater.newer('0.10.0', '0.9.9')); self.assertFalse(updater.newer('0.4.0', '0.4.0'))
        self.assertTrue(updater.newer('1.0', '0.4.0'))

    def test_only_github_https(self):
        import updater
        self.assertTrue(updater.safe_link(updater.MANIFEST_URL))
        self.assertFalse(updater.safe_link('http://github.com/x')); self.assertFalse(updater.safe_link('https://evil.example/x'))



class CartoonTests(unittest.TestCase):
    def test_anime4k_files_parse_and_plan(self):
        import anime4k
        for size in ('M', 'L'):
            restore, upscale = anime4k.load(size)
            self.assertEqual(restore[-1]['save'], 'MAIN'); self.assertEqual(upscale[-1]['save'], 'MAIN')
            self.assertIn('#version 130', anime4k.fragment(upscale[-1]))
        self.assertEqual(anime4k.plan(854, 480, 1080)[0], 1); self.assertEqual(anime4k.plan(854, 480, 1440)[0], 2)
        self.assertEqual(anime4k.plan(1920, 1080, 1080)[0], 0)
        self.assertEqual(anime4k.rpn(['MAIN.w', '2', '*'], {'MAIN': (640, 360)}), 1280)


if __name__ == '__main__': unittest.main()


class FilterTests(unittest.TestCase):
    def test_filters_keep_shape_and_change_dull_frames(self):
        import numpy as np, filters
        rng = np.random.default_rng(1)
        frame = (rng.integers(90, 140, (72, 128, 4))).astype(np.uint8)
        e = filters.Enhancer(); out = e.apply(frame)
        self.assertEqual(out.shape, frame.shape); self.assertEqual(out.dtype, np.uint8)
        self.assertGreater(out[..., :3].std(), frame[..., :3].std())
        soft = np.full_like(frame, 100)
        self.assertEqual(filters.clean(frame, soft, 0) is frame, True)
        self.assertLess(np.abs(filters.clean(frame, soft, 3).astype(int) - 100).mean(), np.abs(frame.astype(int) - 100).mean())
