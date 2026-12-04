import 'package:flutter_test/flutter_test.dart';
import 'package:keepcard_customer/src/auth/auth_messages.dart';

void main() {
  group('validateOptionalPhone', () {
    const accepted = [null, '', '  ', '(84) 99818-3984', '84 3322-1100', '+55 84 99818 3984'];
    for (final phone in accepted) {
      test('accepts ${phone ?? 'null'}', () => expect(validateOptionalPhone(phone), isNull));
    }

    const rejected = ['99818', '99818-3984', '+55 84 99818 39841'];
    for (final phone in rejected) {
      test('rejects $phone', () => expect(validateOptionalPhone(phone), isNotNull));
    }
  });
}
