import unittest, tempfile
from pathlib import Path
from safe_analyze import candidate_ranges, subtitle_candidates
class DraftTests(unittest.TestCase):
    def test_merge_and_bound(self):
        self.assertEqual(candidate_ranges([0,500,9500],10000),[
            {"start_ms":0,"end_ms":1500,"category":"sexual"},
            {"start_ms":9000,"end_ms":10000,"category":"sexual"}])
    def test_operator_subtitles(self):
        with tempfile.TemporaryDirectory() as d:
            p=Path(d)/'t.srt'; p.write_text('1\n00:00:01,000 --> 00:00:03,000\nplaceholder\n\n2\n00:00:04,000 --> 00:00:05,000\nother',encoding='utf-8')
            self.assertEqual(subtitle_candidates(p,['placeholder'],4500),[{"start_ms":1000,"end_ms":3000,"category":"language"}])
if __name__=="__main__":unittest.main()
