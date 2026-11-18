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

if __name__ == '__main__': unittest.main()
