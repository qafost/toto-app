import React from 'react';
import renderer from 'react-test-renderer';
import App from '../App';

test('p1 renders the pigeon screen', () => {
  const t = renderer.create(<App />);
  const json = JSON.stringify(t.toJSON());
  expect(json).toContain('الحمامة وصلت');
  expect(json).toContain('في ورقة في بوقها.');
  expect(json).toContain('دوسي عليها');
  expect(json).toContain('svg');
  expect(json.length).toBeGreaterThan(2000);
  console.log('P1_TREE_OK nodes=' + (json.match(/"type"/g) || []).length);
});
