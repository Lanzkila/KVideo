# frozen_string_literal: true

require "pathname"

module KVideoReleaseMetadata
  class MetadataError < StandardError; end

  VERSION_ASSIGNMENT = /
    val\s+currentVersion\s*:\s*Version\s*=\s*Version\.
    (Alpha|Beta|Stable|ReleaseCandidate)\s*\(
    \s*versionMajor\s*=\s*(\d+)\s*,
    \s*versionMinor\s*=\s*(\d+)\s*,
    \s*versionPatch\s*=\s*(\d+)
    (?:\s*,\s*versionBuild\s*=\s*(\d+))?
    \s*,?\s*\)
  /x

  VARIANT_CODES = {
    "Alpha" => 100,
    "Beta" => 200,
    "ReleaseCandidate" => 300,
    "Stable" => 400
  }.freeze

  def self.parse_version_file(path)
    source = File.read(path, encoding: "UTF-8")
    match = source.match(VERSION_ASSIGNMENT)

    unless match
      raise MetadataError,
            "Could not parse currentVersion from #{path}. Expected Version.<Channel>(versionMajor, versionMinor, versionPatch[, versionBuild])."
    end

    channel = match[1]
    major = Integer(match[2], 10)
    minor = Integer(match[3], 10)
    patch = Integer(match[4], 10)
    build = match[5] ? Integer(match[5], 10) : 0

    validate_parts!(channel, major, minor, patch, build)

    version = case channel
              when "Alpha" then "#{major}.#{minor}.#{patch}-alpha.#{build}"
              when "Beta" then "#{major}.#{minor}.#{patch}-beta.#{build}"
              when "ReleaseCandidate" then "#{major}.#{minor}.#{patch}-rc.#{build}"
              when "Stable"
                build.positive? ? "#{major}.#{minor}.#{patch}.#{build}" : "#{major}.#{minor}.#{patch}"
              end

    version_code = major * 100_000_000 +
                   minor * 1_000_000 +
                   patch * 10_000 +
                   build * 10 +
                   VARIANT_CODES.fetch(channel)

    if version_code < 1 || version_code > 2_100_000_000
      raise MetadataError, "Calculated Android versionCode is invalid: #{version_code}"
    end

    {
      channel: channel,
      version: version,
      version_code: version_code,
      major: major,
      minor: minor,
      patch: patch,
      build: build
    }
  rescue Errno::ENOENT => error
    raise MetadataError, "Version source file is missing: #{error.message}"
  rescue EncodingError => error
    raise MetadataError, "Version source is not valid UTF-8: #{error.message}"
  end

  def self.validate!(root:)
    repository_root = File.expand_path(root)
    version_file = File.join(repository_root, "buildSrc", "src", "main", "kotlin", "Version.kt")
    metadata = parse_version_file(version_file)

    notes_path = File.join(repository_root, "release-notes", "v#{metadata.fetch(:version)}.md")
    unless File.file?(notes_path)
      raise MetadataError,
            "Release notes are missing: #{relative_path(repository_root, notes_path)}. Copy release-notes/_TEMPLATE.md and create the version-matched file before publishing."
    end

    notes = File.read(notes_path, encoding: "UTF-8")
    if notes.strip.empty?
      raise MetadataError, "Release notes are empty: #{relative_path(repository_root, notes_path)}"
    end

    expected_heading = "# KVideo v#{metadata.fetch(:version)}"
    first_h1 = notes.each_line.map(&:strip).find { |line| line.start_with?("# ") }

    unless first_h1 == expected_heading
      raise MetadataError,
            "#{relative_path(repository_root, notes_path)} must start with the heading '#{expected_heading}'."
    end

    metadata.merge(
      release_notes_path: relative_path(repository_root, notes_path)
    )
  rescue Errno::ENOENT => error
    raise MetadataError, "Unable to read release metadata: #{error.message}"
  rescue EncodingError => error
    raise MetadataError, "Release notes are not valid UTF-8: #{error.message}"
  end

  def self.validate_parts!(channel, major, minor, patch, build)
    unless major.between?(0, 20) && minor.between?(0, 99) &&
           patch.between?(0, 99) && build.between?(0, 9)
      raise MetadataError,
            "Version parts are outside the supported ranges (major 0-20, minor/patch 0-99, build 0-9)."
    end

    if channel != "Stable" && build.zero?
      raise MetadataError, "#{channel} versions must define versionBuild greater than zero."
    end
  end
  private_class_method :validate_parts!

  def self.relative_path(root, path)
    Pathname.new(path).relative_path_from(Pathname.new(root)).to_s
  end
  private_class_method :relative_path
end
