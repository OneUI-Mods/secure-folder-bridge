# Secure Folder Bridge

[![GitHub stars](https://img.shields.io/github/stars/OneUI-Mods/secure-folder-bridge?style=flat-square&color=e0a500)](https://github.com/OneUI-Mods/secure-folder-bridge/stargazers)
[![GitHub release downloads](https://img.shields.io/github/downloads/OneUI-Mods/secure-folder-bridge/total?style=flat-square&color=007ec6)](https://github.com/OneUI-Mods/secure-folder-bridge/releases)
[![GitHub release](https://img.shields.io/github/v/release/OneUI-Mods/secure-folder-bridge?style=flat-square&color=2da44e)](https://github.com/OneUI-Mods/secure-folder-bridge/releases/latest)

[日本語](../README.md) · [English](../README.en.md) · 한국어 · [简体中文](README.zh-CN.md) · [繁體中文](README.zh-TW.md) · [Русский](README.ru.md) · [Português (Brasil)](README.pt-BR.md) · [Bahasa Indonesia](README.id.md) · [Türkçe](README.tr.md) · [Español](README.es.md)

설치에는 Android 17(API 37) 이상이 필요합니다.

Galaxy의 보안 폴더(Secure Folder) 내부 파일을 일반 프로필과 직장 프로필의 파일 관리자에서 일반 폴더처럼 열고 읽고 쓸 수 있게 해주는 root 앱입니다. 파일을 복사하지 않고 내부 저장소의 `SecureFolder`를 원본 공유 저장소에 직접 연결합니다.

## 화면 및 설정

Material 3 컴포넌트를 사용하며 기기의 라이트/다크 테마를 따릅니다. Material 3 Dynamic Color 지원 기기에서는 **Material You** 스위치(기본 켜짐)로 배경화면에 맞춘 테마 색상을 적용하며, 끄거나 미지원 기기에서는 기본 블루 테마를 사용합니다.

상단 카드에서 연결 상태와 읽기/쓰기 모드를 확인하고, 일반·직장 프로필 카드에서 각각 경로를 복사할 수 있습니다. 연결 중에는 대상·읽기/쓰기 모드·잠금 동작이 고정되며 오류 상세는 별도 카드에 표시됩니다.

오른쪽 상단 메뉴의 **오픈소스 라이선스**에서 앱 본체와 라이브러리 라이선스를 전체 화면으로 검색·열람·복사할 수 있습니다.

## 지원 언어

앱 UI는 공통 10개 언어에 독일어와 프랑스어를 포함한 **12개 언어**를 지원합니다.

- English (`en`), 日本語 (`ja`), 한국어 (`ko`), 简体中文 (`zh-CN`), 繁體中文 (`zh-TW`), Русский (`ru`), Português (Brasil) (`pt-BR`), Bahasa Indonesia (`id`), Türkçe (`tr`), Español (`es`), Deutsch (`de`), Français (`fr`)

기본값은 기기 언어를 따릅니다. 오른쪽 상단 메뉴의 **언어** 또는 Android **설정 → 애플리케이션 → Secure Folder Bridge → 언어**에서 앱 단독 언어를 변경할 수 있습니다.

## 사용 방법

1. [OneUI Mods Manager](https://github.com/OneUI-Mods/OneUIModsManager) 또는 [GitHub Releases](https://github.com/OneUI-Mods/secure-folder-bridge/releases/latest)에서 앱을 설치하고 KernelSU에서 root 권한을 허용합니다.
2. **폴더 연결**을 켭니다. 보안 폴더 잠금 해제가 필요할 때 기본 설정에서는 해제 화면을 자동으로 열지 않고 대기합니다. 대기 알림을 누르거나 보안 폴더를 직접 열어 잠금을 해제하면 즉시 연결됩니다.
3. Samsung 내 파일 등에서 내부 저장소의 `SecureFolder`를 엽니다.

빠른 설정 편집 화면에서 **폴더 연결** 타일을 추가할 수 있습니다. 한 번 누르면 연결되고, 연결됨·연결 중·해제 대기 상태에서 다시 누르면 중지합니다. 자동 연결 및 타일 연결 시 해제 대기 알림을 받으려면 앱의 **알림 허용**을 누르세요.

## 잠금 동작 및 자동 연결

**기본 설정에서는 화면이 꺼지거나 본체·보안 폴더가 다시 잠긴 뒤에도 공유 저장소 읽기 권한이 있는 앱에서 원본 파일에 접근할 수 있습니다.** 공유를 중단하려면 연결을 끄세요.

- **빠른 연결(기본 켜짐)**: 재부팅 후 보안 폴더를 한 번 해제하면 저장소가 복호화된 동안 다시 잠겨도 해제 없이 즉시 연결합니다. 끄면 보안 폴더 잠금 시 연결을 끊고 해제 전까지 연결하지 않습니다.
- **화면 꺼짐 후에도 연결 유지(기본 켜짐)**: 화면이 꺼지거나 잠겨도 연결을 유지하며, 대기 시 백그라운드 폴링 빈도를 낮춰 배터리를 절약합니다. 끄면 화면 꺼짐/잠금 시 연결을 끊습니다.
- **연결 전 확인(기본 꺼짐)**: 앱에서 연결할 때 확인 대화상자를 표시합니다(타일은 항상 원탭 연결).
- **잠금 해제 화면 자동 열기(기본 꺼짐)**: 앱이나 빠른 설정 타일에서 연결할 때 잠금 해제가 필요한 경우에만 보안 폴더 해제 화면을 자동으로 엽니다.
- **시작 시 자동 연결(기본 켜짐)**: 기기 첫 잠금 해제 후 한 번 연결을 시도하며 필요 시 알림으로 대기합니다.

## 연결 대상 및 읽기/쓰기

**직장 프로필에도 표시**는 기본 켜짐으로, 일반 사용자(0)와 직장 사용자(10)의 내부 저장소에 각각 `SecureFolder`를 연결합니다. 두 경로 모두 동일한 원본을 가리키며 편집 내용이 공유됩니다. 직장 프로필이 없으면 일반 측만 동작합니다.

기본값은 **읽기/쓰기**이므로 생성·편집·이동·삭제가 보안 폴더 원본에 직접 반영됩니다. 변경을 막으려면 연결 전 **읽기 전용**을 켜세요.

## 지원 범위

- `arm64-v8a` 전용 APK이며 `minSdk`와 `targetSdk` 모두 37입니다.
- 릴리스 빌드는 R8 코드·리소스 축소와 위 12개 언어 한정 패키징으로 크기를 줄였습니다.
- root와 글로벌 mount namespace를 지원하는 KernelSU가 필요합니다.
- 보안 폴더가 사용자 150으로 동작하는 Galaxy를 대상으로 하며 Galaxy S26 Ultra / Android 17에서 명령 수준 검증을 수행했습니다.
- 사진·Download 등 공유 저장소만 연결하며 앱 내부 전용 데이터는 제외됩니다. 연결 경로는 `/storage/emulated/0/SecureFolder` 및 `/storage/emulated/10/SecureFolder`입니다.
- 읽기 전용 모드는 Linux detached mount API를 사용하며, 미지원 환경에서는 읽기/쓰기로 임의 전환하지 않고 오류로 중단합니다.

연결 중에는 활성화된 프로필의 공유 저장소 권한 앱에서 내용이 보입니다. 연결 해제는 새 경로 접근만 차단하며 이미 열린 파일이나 썸네일·복사본을 삭제하지 않습니다. 인증 정보, 암호화, 원본 소유권, SELinux 정책은 변경하지 않습니다.

## 검증 및 라이선스

소스·빌드 방법·검증 범위는 [개발자 문서](development.md)와 [빌드 환경](build-environment.md)을 참고하세요.

본 앱은 [MIT License](../LICENSE)로 배포되며 의존 라이브러리 정보는 [NOTICE](../NOTICE)에 포함되어 있습니다.

## 개발 후원하기

이 프로젝트가 도움이 되었다면 [GitHub Sponsors](https://github.com/sponsors/ryuya0124)를 통해 개발을 후원해 주세요.

[![개발 후원하기](https://img.shields.io/badge/Sponsor-EA4AAA?style=for-the-badge&logo=githubsponsors&logoColor=white)](https://github.com/sponsors/ryuya0124)
