const jre = goog.require('jre');

/** @define {string} */
const crysknifeTrustedtypePolicyName =
    goog.define('crysknife.trustedtype.policy.name', 'crysknife');
jre.addSystemPropertyFromGoogDefine(
    'crysknife.trustedtype.policy.name', crysknifeTrustedtypePolicyName);

/** @define {string} */
const crysknifeTrustedtypeScriptUrlAllowlist =
    goog.define('crysknife.trustedtype.script.url.allowlist', '');
jre.addSystemPropertyFromGoogDefine(
    'crysknife.trustedtype.script.url.allowlist', crysknifeTrustedtypeScriptUrlAllowlist);
