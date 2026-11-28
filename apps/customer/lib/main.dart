import 'package:material_ui/material_ui.dart';

import 'src/app.dart';
import 'src/config.dart';

void main() {
  runApp(KeepCardApp(config: AppConfig.fromEnvironment()));
}
