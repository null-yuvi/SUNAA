#!/usr/bin/perl
use strict;
use warnings;

my @files = @ARGV;
die "usage: rebrand_sunaa.pl file...\n" unless @files;

for my $f (@files) {
  open my $in, '<:raw', $f or die "open $f: $!";
  local $/;
  my $c = <$in>;
  close $in;
  next unless defined $c;
  my $orig = $c;

  # Brand name in visible text. Keep the old name where it is a credit/history note.
  $c =~ s/>SUNAA</>SUNAA</g;
  $c =~ s/>SUNAA dev</>SUNAA dev</g;
  $c =~ s/>SUNAA Mix Lab</>SUNAA Mix Lab</g;
  $c =~ s/"SUNAA"/"SUNAA"/g;
  $c =~ s/SUNAA diagnostic report/SUNAA diagnostic report/g;
  $c =~ s/SUNAA player \(ExoPlayer\)/SUNAA player (ExoPlayer)/g;
  $c =~ s/Prove this is SUNAA/Prove this is SUNAA/g;
  $c =~ s/Copy SUNAA logcat/Copy SUNAA logcat/g;
  $c =~ s/Join the SUNAA community/Join the SUNAA community/g;
  $c =~ s/SUNAA now has a Discord server/SUNAA now has a Discord server/g;
  $c =~ s/SUNAA\'s own keys/SUNAA\'s own keys/g;
  $c =~ s/SUNAA\'s own count/SUNAA\'s own count/g;
  $c =~ s/your SUNAA settings backup/your SUNAA settings backup/g;
  $c =~ s/SUNAA never sees/SUNAA never sees/g;
  $c =~ s/set SUNAA runs/set SUNAA runs/g;
  $c =~ s/SUNAA plays itself/SUNAA plays itself/g;
  $c =~ s/from the song\'s length/the song\'s length/g;
  $c =~ s/under SUNAA runs/under SUNAA runs/g;
  $c =~ s/until SUNAA restarts/until SUNAA restarts/g;
  $c =~ s/is asked first, until SUNAA restarts/is asked first, until SUNAA restarts/g;
  $c =~ s/slider_style_sunaa/slider_style_sunaa/g;
  $c =~ s/>SUNAA</>SUNAA</g;

  # Repo and release links -> https://github.com/null-yuvi/SUNAA
  $c =~ s{https://github\.com/caruno-git/SUNAA}{https://github.com/null-yuvi/SUNAA}g;
  $c =~ s{https://sunaa\.caruno\.wtf/carunodev/SUNAA}{https://github.com/null-yuvi/SUNAA}g;
  $c =~ s{caruno-git/SUNAA}{null-yuvi/SUNAA}g;
  $c =~ s{carunodev/SUNAA}{null-yuvi/SUNAA}g;
  $c =~ s{/api/v1/repos/null-yuvi/SUNAA/releases}{/repos/null-yuvi/SUNAA/releases}g;

  next if $c eq $orig;
  open my $out, '>:raw', $f or die "write $f: $!";
  print $out $c;
  close $out;
  print "changed: $f\n";
}
