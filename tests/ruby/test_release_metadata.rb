# frozen_string_literal: true

require "minitest/autorun"
require "tmpdir"
require "fileutils"
require_relative "../../fastlane/lib/release_metadata"

class ReleaseMetadataTest < Minitest::Test
  def with_repository
    Dir.mktmpdir("kvideo-release-metadata") do |root|
      version_dir = File.join(root, "buildSrc", "src", "main", "kotlin")
      notes_dir = File.join(root, "release-notes")
      FileUtils.mkdir_p(version_dir)
      FileUtils.mkdir_p(notes_dir)

      yield root, version_dir, notes_dir
    end
  end

  def write_version(version_dir, declaration)
    File.write(File.join(version_dir, "Version.kt"), declaration, encoding: "UTF-8")
  end

  def test_parses_multiline_alpha_version_with_kotlin_trailing_comma
    with_repository do |_root, version_dir, _notes_dir|
      write_version(
        version_dir,
        <<~KOTLIN
          val currentVersion: Version =
              Version.Alpha(
                  versionMajor = 0,
                  versionMinor = 1,
                  versionPatch = 0,
                  versionBuild = 1,
              )
        KOTLIN
      )

      metadata = KVideoReleaseMetadata.parse_version_file(
        File.join(version_dir, "Version.kt")
      )

      assert_equal "0.1.0-alpha.1", metadata.fetch(:version)
      assert_equal 1_000_110, metadata.fetch(:version_code)
      assert_equal "Alpha", metadata.fetch(:channel)
    end
  end

  def test_parses_stable_version_without_build_component
    with_repository do |_root, version_dir, _notes_dir|
      write_version(
        version_dir,
        "val currentVersion: Version = Version.Stable(versionMajor = 1, versionMinor = 2, versionPatch = 3)"
      )

      metadata = KVideoReleaseMetadata.parse_version_file(
        File.join(version_dir, "Version.kt")
      )

      assert_equal "1.2.3", metadata.fetch(:version)
      assert_equal 102_030_400, metadata.fetch(:version_code)
    end
  end

  def test_parses_the_actual_repository_version_file
    version_file = File.expand_path("../../buildSrc/src/main/kotlin/Version.kt", __dir__)
    metadata = KVideoReleaseMetadata.parse_version_file(version_file)

    assert_equal "0.1.0-alpha.1", metadata.fetch(:version)
    assert_equal 1_000_110, metadata.fetch(:version_code)
  end

  def test_rejects_out_of_range_version_components
    with_repository do |_root, version_dir, _notes_dir|
      write_version(
        version_dir,
        "val currentVersion: Version = Version.Stable(versionMajor = 0, versionMinor = 100, versionPatch = 0)"
      )

      error = assert_raises(KVideoReleaseMetadata::MetadataError) do
        KVideoReleaseMetadata.parse_version_file(File.join(version_dir, "Version.kt"))
      end

      assert_match(/outside the supported ranges/, error.message)
    end
  end

  def test_release_notes_must_exist_and_match_the_source_version
    with_repository do |root, version_dir, notes_dir|
      write_version(
        version_dir,
        "val currentVersion: Version = Version.Alpha(versionMajor = 0, versionMinor = 1, versionPatch = 0, versionBuild = 1)"
      )
      notes_path = File.join(notes_dir, "v0.1.0-alpha.1.md")
      File.write(notes_path, "# KVideo v0.1.0-alpha.1\n\n## Highlights\n", encoding: "UTF-8")

      metadata = KVideoReleaseMetadata.validate!(root: root)

      assert_equal "0.1.0-alpha.1", metadata.fetch(:version)
      assert_equal "release-notes/v0.1.0-alpha.1.md", metadata.fetch(:release_notes_path)
    end
  end

  def test_release_notes_heading_mismatch_is_rejected
    with_repository do |root, version_dir, notes_dir|
      write_version(
        version_dir,
        "val currentVersion: Version = Version.Alpha(versionMajor = 0, versionMinor = 1, versionPatch = 0, versionBuild = 1)"
      )
      File.write(
        File.join(notes_dir, "v0.1.0-alpha.1.md"),
        "# KVideo v0.1.0\n",
        encoding: "UTF-8"
      )

      error = assert_raises(KVideoReleaseMetadata::MetadataError) do
        KVideoReleaseMetadata.validate!(root: root)
      end

      assert_match(/must start with the heading/, error.message)
    end
  end

  def test_missing_release_notes_are_rejected
    with_repository do |root, version_dir, _notes_dir|
      write_version(
        version_dir,
        "val currentVersion: Version = Version.Alpha(versionMajor = 0, versionMinor = 1, versionPatch = 0, versionBuild = 1)"
      )

      error = assert_raises(KVideoReleaseMetadata::MetadataError) do
        KVideoReleaseMetadata.validate!(root: root)
      end

      assert_match(/Release notes are missing/, error.message)
    end
  end
end
