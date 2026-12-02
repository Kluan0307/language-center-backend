/* Repairs replacement characters saved by a non-Unicode terminal client. */
const { mysql, assert } = require('./data-common.cjs');

// Unicode escapes deliberately keep this maintenance script safe in legacy
// Windows PowerShell consoles that may otherwise save/read UTF-8 incorrectly.
const fixes = [
  { table: 'school_classes', id: 57, column: 'name', expected: 'Giao ti\u1ebfp c\u01a1 b\u1ea3n - T\u1ed1i th\u1ee9 N\u0103m v\u00e0 chi\u1ec1u th\u1ee9 B\u1ea3y' },
  { table: 'students', id: 805, column: 'full_name', expected: 'H\u1ecdc vi\u00ean Demo' },
];

for (const fix of fixes) {
  const value = fix.expected.replaceAll("'", "''");
  mysql(`UPDATE ${fix.table} SET ${fix.column} = '${value}' WHERE id = ${fix.id}`);
  const actual = mysql(`SELECT ${fix.column} FROM ${fix.table} WHERE id = ${fix.id}`).trim();
  assert.equal(actual, fix.expected, `${fix.table}.${fix.column} was not stored as UTF-8`);
}
const malformed = mysql("SELECT COUNT(*) FROM school_classes WHERE name LIKE '%?%'").trim();
assert.equal(Number(malformed), 0, 'A class name still contains replacement question marks');
const malformedStudentNames = mysql("SELECT COUNT(*) FROM students WHERE full_name LIKE '%?%'").trim();
assert.equal(Number(malformedStudentNames), 0, 'A student name still contains replacement question marks');
console.log('Repaired Unicode data for demo student HV0805 and class GT-DEMO-01.');
