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

if __name__ == '__main__': unittest.main()
