import 'package:material_ui/material_ui.dart';

import 'auth_api.dart';
import 'session.dart';
import 'session_store.dart';

/// Where the app is in the authentication flow.
enum AuthStatus {
  /// Reading the saved session at startup.
  restoring,

  /// No valid session: show the login screen.
  signedOut,

  /// A valid [AuthController.session] exists.
  signedIn,
}

/// Holds the current session and runs sign-up, login, restore and logout.
class AuthController extends ChangeNotifier {
  /// Creates the controller; [now] is injectable for tests.
  AuthController({required this._api, required this._store, DateTime Function()? now}) : _now = now ?? DateTime.now;

  final AuthApi _api;
  final SessionStore _store;
  final DateTime Function() _now;

  AuthStatus _status = AuthStatus.restoring;
  Session? _session;

  /// Current step of the flow.
  AuthStatus get status => _status;

  /// The session while [status] is [AuthStatus.signedIn].
  Session? get session => _session;

  /// Loads the saved session and checks it with the API; any problem leads to [AuthStatus.signedOut].
  Future<void> restore() async {
    final saved = await _store.read();
    if (saved == null || saved.isExpiredAt(_now())) {
      await _signOutLocally();
      return;
    }
    try {
      await _signIn(await _api.refreshAccount(saved));
    } on AuthException catch (exception) {
      if (exception.error == AuthError.unavailable) {
        _setSignedIn(saved);
      } else {
        await _signOutLocally();
      }
    }
  }

  /// Creates an account; throws [AuthException] on failure.
  Future<void> signUp({required String name, required String email, required String password, String? phone}) async =>
      _signIn(await _api.signUp(name: name, email: email, password: password, phone: phone));

  /// Logs in; throws [AuthException] on failure.
  Future<void> logIn({required String email, required String password}) async =>
      _signIn(await _api.logIn(email: email, password: password));

  /// Signs in with a Google ID token; throws [AuthException] on failure.
  Future<void> signInWithGoogle(String idToken) async => _signIn(await _api.signInWithGoogle(idToken));

  /// Forgets the session.
  Future<void> logOut() => _signOutLocally();

  Future<void> _signIn(Session session) async {
    await _store.write(session);
    _setSignedIn(session);
  }

  void _setSignedIn(Session session) {
    _session = session;
    _status = AuthStatus.signedIn;
    notifyListeners();
  }

  Future<void> _signOutLocally() async {
    await _store.clear();
    _session = null;
    _status = AuthStatus.signedOut;
    notifyListeners();
  }
}
