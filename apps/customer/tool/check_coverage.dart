import 'dart:io';

const _defaultMinimum = 80.0;
const _lcovPath = 'coverage/lcov.info';

/// Fails when line coverage in `coverage/lcov.info` is below the minimum (first argument, default 80).
void main(List<String> args) {
  final minimum = args.isEmpty ? _defaultMinimum : double.parse(args.first);
  final lcov = File(_lcovPath);
  if (!lcov.existsSync()) {
    stderr.writeln('$_lcovPath not found; run `flutter test --coverage` first.');
    exit(2);
  }

  var found = 0;
  var hit = 0;
  for (final line in lcov.readAsLinesSync()) {
    if (line.startsWith('LF:')) {
      found += int.parse(line.substring(3));
    } else if (line.startsWith('LH:')) {
      hit += int.parse(line.substring(3));
    }
  }

  final coverage = found == 0 ? 100.0 : hit * 100 / found;
  stdout.writeln('Line coverage: ${coverage.toStringAsFixed(1)}% ($hit/$found), minimum $minimum%');
  if (coverage < minimum) {
    exit(1);
  }
}
