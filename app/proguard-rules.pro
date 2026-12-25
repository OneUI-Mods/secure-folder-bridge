# ==============================================================================
# secure-folder-bridge R8 最適化ルール
# ==============================================================================

# アクセス最適化・内部パッケージ集約を有効化
-allowaccessmodification
-repackageclasses 'o'

# app_process からクラス名指定で起動されるルート実行エントリーポイントを保持
-keep class dev.ryuya.securefolderbridge.RootMain {
    public static void main(java.lang.String[]);
}
